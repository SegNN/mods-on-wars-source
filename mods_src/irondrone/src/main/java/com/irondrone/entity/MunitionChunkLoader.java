package com.irondrone.entity;

import com.irondrone.IronDrone;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;
import org.jetbrains.annotations.Nullable;

public final class MunitionChunkLoader {
    private static final int LOOKAHEAD_TICKS = 30;
    private static final int FAR_TICKS = 160;
    private static final double FAST = 4.0;
    private static final double LOOKAHEAD_MAX = 640.0;
    private static final int LOAD_WAIT_TICKS = 1200;
    private static final int CHECK_TICKS = 20;
    public static final TicketController TICKETS = new TicketController(
        IronDrone.id("munitions"), (level, helper) -> new ArrayList<>(helper.getEntityTickets().keySet()).forEach(helper::removeAllTickets)
    );
    private static final Map<Entity, Integer> CARRIED = new WeakHashMap<>();
    private static final Map<Long, Integer> guessed = new LinkedHashMap<Long, Integer>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Entry<Long, Integer> eldest) {
            return this.size() > 64;
        }
    };
    private static ServerLevel guessedLevel;
    private static final Map<MunitionChunkLoader.Letting, Long> letting = new LinkedHashMap<>();
    private static final List<MunitionChunkLoader.Waiting> waiting = new ArrayList<>();
    private static final int WORK_WAIT_TICKS = 600;
    private static final int MOST_WAITING = 8;
    private final Entity owner;
    private final Set<Long> forced = new HashSet<>();
    private final Set<Long> ahead = new HashSet<>();
    private final Set<Long> far = new HashSet<>();
    @Nullable
    private UUID farKey;
    @Nullable
    private UUID farOf;
    private long center = Long.MIN_VALUE;
    private final int here;
    private final int wayRings;
    private long pinned = Long.MIN_VALUE;
    private static final TicketType<UUID> HELD = TicketType.create("irondrone_held", Comparator.<UUID>naturalOrder());
    private static final int TICKING = 2;
    private static final int WAY = 1;
    private static final int LOADED = 0;
    private static final Map<GuidedMunition, Long> stuckLogged = new WeakHashMap<>();

    public static void carry(Entity round) {
        CARRIED.put(round, null);
    }

    public static boolean loaded(Level level, BlockPos at) {
        return level instanceof ServerLevel server ? server.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4) != null : level.hasChunkAt(at);
    }

    public static boolean loaded(Level level, AABB box) {
        int x0 = Mth.floor(box.minX) >> 4;
        int x1 = Mth.floor(box.maxX) >> 4;
        int z0 = Mth.floor(box.minZ) >> 4;
        int z1 = Mth.floor(box.maxZ) >> 4;
        ServerLevel server = level instanceof ServerLevel s ? s : null;

        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                if (server != null ? server.getChunkSource().getChunkNow(x, z) == null : !level.hasChunk(x, z)) {
                    return false;
                }
            }
        }

        return true;
    }

    public static int groundNow(ServerLevel level, int x, int z) {
        if (loaded(level, new BlockPos(x, 0, z))) {
            return level.getHeight(Types.MOTION_BLOCKING, x, z);
        } else {
            long key = ChunkPos.asLong(x, z);
            if (guessedLevel != level) {
                guessedLevel = level;
                guessed.clear();
            }

            Integer known = guessed.get(key);
            if (known != null) {
                return known;
            } else {
                int y;
                try {
                    y = level.getChunkSource().getGenerator().getBaseHeight(x, z, Types.MOTION_BLOCKING, level, level.getChunkSource().randomState());
                } catch (RuntimeException var8) {
                    y = level.getSeaLevel();
                }

                guessed.put(key, y);
                return y;
            }
        }
    }

    public static void offLand(Entity e) {
        if (e.level() instanceof ServerLevel level && !loaded(level, e.blockPosition())) {
            if (e.isAddedToLevel()) {
                e.onRemovedFromLevel();
            }

            for (Entity hung : e.getPassengers()) {
                if (hung.isAddedToLevel()) {
                    hung.onRemovedFromLevel();
                }
            }
        }
    }

    public static boolean loaded(Level level, Vec3 from, Vec3 step, double pad) {
        return loaded(level, new AABB(from, from.add(step)).inflate(pad, 0.0, pad));
    }

    public static void holdAround(ServerLevel level, UUID owner, long center) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                hold(level, owner, ChunkPos.asLong(ChunkPos.getX(center) + dx, ChunkPos.getZ(center) + dz), true);
            }
        }
    }

    public static void letGoAround(ServerLevel level, UUID owner, long center) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                letGo(level, owner, ChunkPos.asLong(ChunkPos.getX(center) + dx, ChunkPos.getZ(center) + dz), true);
            }
        }
    }

    public static void whenLoaded(ServerLevel level, Collection<BlockPos> spots, Runnable then) {
        whenLoaded(level, null, spots, then);
    }

    public static void whenLoaded(ServerLevel level, @Nullable UUID by, Collection<BlockPos> spots, Runnable then) {
        Set<Long> missing = new HashSet<>();

        for (BlockPos spot : spots) {
            if (!loaded(level, spot)) {
                missing.add(ChunkPos.asLong(spot));
            }
        }

        if (missing.isEmpty()) {
            then.run();
        } else {
            if (by != null && waiting.stream().filter(w -> by.equals(w.by())).count() >= 8L) {
                Iterator<MunitionChunkLoader.Waiting> it = waiting.iterator();

                while (it.hasNext()) {
                    MunitionChunkLoader.Waiting w = it.next();
                    if (by.equals(w.by())) {
                        it.remove();
                        letGoLand(w);
                        break;
                    }
                }
            }

            UUID ticket = UUID.randomUUID();
            long[] chunks = missing.stream().mapToLong(Long::longValue).toArray();

            for (long chunk : chunks) {
                holdToRead(level, ticket, chunk);
            }

            waiting.add(new MunitionChunkLoader.Waiting(level, ticket, chunks, then, level.getGameTime() + 600L, by));
        }
    }

    private static void doWaiting() {
        if (!waiting.isEmpty()) {
            List<MunitionChunkLoader.Waiting> due = new ArrayList<>();
            Iterator<MunitionChunkLoader.Waiting> it = waiting.iterator();

            while (it.hasNext()) {
                MunitionChunkLoader.Waiting w = it.next();
                boolean there = true;

                for (long chunk : w.chunks()) {
                    if (w.level().getChunkSource().getChunkNow(ChunkPos.getX(chunk), ChunkPos.getZ(chunk)) == null || !w.level().areEntitiesLoaded(chunk)) {
                        there = false;
                        break;
                    }
                }

                if (there || w.level().getGameTime() > w.until()) {
                    it.remove();
                    due.add(w);
                }
            }

            for (MunitionChunkLoader.Waiting w : due) {
                try {
                    w.then().run();
                } catch (RuntimeException var9) {
                    IronDrone.LOGGER.error("Work that waited for its land failed", var9);
                }

                letGoLand(w);
            }
        }
    }

    private static void letGoLand(MunitionChunkLoader.Waiting w) {
        for (long chunk : w.chunks()) {
            letGoRead(w.level(), w.ticket(), chunk);
        }
    }

    MunitionChunkLoader(Entity owner) {
        this.owner = owner;
        this.here = owner instanceof MunitionChunkLoader.Carried ? 1 : 2;
        this.wayRings = !(owner instanceof MunitionChunkLoader.Carried) && !(owner instanceof GuidedMunition) ? 2 : 1;
    }

    void update(ServerLevel level) {
        Vec3 v = this.owner.getDeltaMovement();
        boolean free = this.owner instanceof Su24mEntity
            || this.owner instanceof GuidedMunition m && m.fliesFree() && !m.watched() && (v.x * v.x + v.z * v.z > 16.0 || !m.wantsLand())
            || this.owner instanceof HimarsRocketEntity r && r.landless();
        if (this.owner instanceof GuidedMunition) {
            this.pin(level, free);
        }

        ChunkPos pos = this.owner.chunkPosition();
        if (pos.toLong() != this.center) {
            this.center = pos.toLong();
            Set<Long> here = new HashSet<>();
            Set<Long> way = new HashSet<>();
            if (free) {
                this.swap(level, this.forced, here, this.here);
                this.swap(level, this.ahead, way, this.wayRings);
                this.swap(level, this.far, Set.of(), 0, this.farKey());
            } else {
                here.add(pos.toLong());
                double reach = Math.min(640.0, Math.sqrt(v.x * v.x + v.z * v.z) * 30.0);
                Vec3 dir = new Vec3(v.x, 0.0, v.z).normalize();

                for (double d = 8.0; d < reach; d += 8.0) {
                    way.add(ChunkPos.asLong(BlockPos.containing(this.owner.position().add(dir.scale(d)))));
                }

                here.add(ChunkPos.asLong(BlockPos.containing(this.owner.getX() + v.x, 0.0, this.owner.getZ() + v.z)));
                if (this.wayRings == this.here) {
                    here.addAll(way);
                    way.clear();
                }

                way.removeAll(here);
                Set<Long> distant = new HashSet<>();
                if (!(this.owner instanceof GuidedMunition mx && mx.getState() == GuidedMunition.State.LOITER)) {
                    double farReach = Math.min(640.0, Math.sqrt(v.x * v.x + v.z * v.z) * 160.0);

                    for (double d = Math.max(8.0, reach); d < farReach; d += 8.0) {
                        distant.add(ChunkPos.asLong(BlockPos.containing(this.owner.position().add(dir.scale(d)))));
                    }

                    distant.removeAll(here);
                    distant.removeAll(way);
                }

                this.swap(level, this.forced, here, this.here);
                this.swap(level, this.ahead, way, this.wayRings);
                this.swap(level, this.far, distant, 0, this.farKey());
            }
        }
    }

    private UUID farKey() {
        UUID id = this.owner.getUUID();
        if (!id.equals(this.farOf)) {
            this.farOf = id;
            this.farKey = UUID.nameUUIDFromBytes(("irondrone:far:" + id).getBytes(StandardCharsets.UTF_8));
        }

        return this.farKey;
    }

    private void swap(ServerLevel level, Set<Long> held, Set<Long> wanted, int rings) {
        this.swap(level, held, wanted, rings, this.owner.getUUID());
    }

    private void swap(ServerLevel level, Set<Long> held, Set<Long> wanted, int rings, UUID key) {
        for (long chunk : wanted) {
            if (!held.contains(chunk)) {
                hold(level, key, chunk, rings, false);
            }
        }

        for (long chunkx : held) {
            if (!wanted.contains(chunkx)) {
                letGo(level, key, chunkx, rings, false);
            }
        }

        held.clear();
        held.addAll(wanted);
    }

    void releaseAll(ServerLevel level) {
        this.swap(level, this.forced, Set.of(), this.here);
        this.swap(level, this.ahead, Set.of(), this.wayRings);
        this.swap(level, this.far, Set.of(), 0, this.farKey());
        this.pin(level, false);
        this.center = Long.MIN_VALUE;
    }

    private void pin(ServerLevel level, boolean want) {
        long chunk = this.owner.chunkPosition().toLong();
        long wanted = !want || chunk != this.pinned && level.getChunkSource().getChunkNow(ChunkPos.getX(chunk), ChunkPos.getZ(chunk)) == null
            ? Long.MIN_VALUE
            : chunk;
        if (wanted != this.pinned) {
            if (this.pinned != Long.MIN_VALUE) {
                letGo(level, this.owner.getUUID(), this.pinned, 0, false);
            }

            if (wanted != Long.MIN_VALUE) {
                hold(level, this.owner.getUUID(), wanted, 0, false);
            }

            this.pinned = wanted;
        }
    }

    void refresh(ServerLevel level) {
        this.center = Long.MIN_VALUE;
        this.update(level);
    }

    static void hold(ServerLevel level, UUID owner, long chunk) {
        hold(level, owner, chunk, 2, true);
    }

    static void letGo(ServerLevel level, UUID owner, long chunk) {
        letGo(level, owner, chunk, 2, true);
    }

    public static void hold(ServerLevel level, UUID owner, long chunk, boolean ticking) {
        hold(level, owner, chunk, 2, ticking);
    }

    public static void letGo(ServerLevel level, UUID owner, long chunk, boolean ticking) {
        letGo(level, owner, chunk, 2, ticking);
    }

    public static void holdToRead(ServerLevel level, UUID owner, long chunk) {
        hold(level, owner, chunk, 0, false);
    }

    public static void letGoRead(ServerLevel level, UUID owner, long chunk) {
        letGo(level, owner, chunk, 0, false);
    }

    public static void holdRound(ServerLevel level, UUID owner, long chunk) {
        hold(level, owner, chunk, 1, false);
    }

    public static void letGoRound(ServerLevel level, UUID owner, long chunk) {
        letGo(level, owner, chunk, 1, false);
    }

    public static void holdLand(ServerLevel level, UUID owner, long chunk, int rings) {
        hold(level, owner, chunk, rings, false);
    }

    public static void letGoLand(ServerLevel level, UUID owner, long chunk, int rings) {
        letGo(level, owner, chunk, rings, false);
    }

    private static void hold(ServerLevel level, UUID owner, long chunk, int rings, boolean fullTicks) {
        letting.remove(new MunitionChunkLoader.Letting(level, owner, chunk, rings, fullTicks));
        level.getChunkSource().addRegionTicket(HELD, new ChunkPos(chunk), rings, owner, fullTicks);
    }

    private static void letGo(ServerLevel level, UUID owner, long chunk, int rings, boolean fullTicks) {
        if (level.getChunkSource().getChunkNow(ChunkPos.getX(chunk), ChunkPos.getZ(chunk)) != null) {
            level.getChunkSource().removeRegionTicket(HELD, new ChunkPos(chunk), rings, owner, fullTicks);
        } else {
            letting.putIfAbsent(new MunitionChunkLoader.Letting(level, owner, chunk, rings, fullTicks), level.getGameTime());
        }
    }

    public static void onServerTick(Post event) {
        Iterator<Entry<MunitionChunkLoader.Letting, Long>> it = letting.entrySet().iterator();

        while (it.hasNext()) {
            Entry<MunitionChunkLoader.Letting, Long> entry = it.next();
            MunitionChunkLoader.Letting l = entry.getKey();
            int x = ChunkPos.getX(l.chunk());
            int z = ChunkPos.getZ(l.chunk());
            if (l.level().getChunkSource().getChunkNow(x, z) != null || l.level().getGameTime() - entry.getValue() > 1200L) {
                l.level().getChunkSource().removeRegionTicket(HELD, new ChunkPos(x, z), l.rings(), l.owner(), l.fullTicks());
                it.remove();
            }
        }

        doWaiting();
        boolean check = event.getServer().getTickCount() % 20 == 0;
        if (check) {
            SiteChunks.tick();
            AloftSaves.tick(event.getServer());
        }

        carryRounds(check);

        for (GuidedMunition m : List.copyOf(GuidedMunition.TRACKED)) {
            if (!m.isRemoved() && !m.isIdle() && m.level() instanceof ServerLevel level) {
                BlockPos at = m.blockPosition();
                if (!level.isPositionEntityTicking(at)) {
                    if (loaded(level, at)) {
                        level.tickNonPassenger(m);
                    } else if (m.fliesFree()) {
                        m.setOldPosAndRot();
                        m.tickCount++;
                        m.tick();
                    }

                    if (check && m.isFlying()) {
                        m.refreshChunks(level);
                        long now = level.getGameTime();
                        Long told = stuckLogged.get(m);
                        if (told == null || now - told > 1200L) {
                            stuckLogged.put(m, now);
                            IronDrone.LOGGER
                                .debug(
                                    "{} at {} {} is on land that does not tick (chunk {}loaded, {} chunks held): flown by hand",
                                    new Object[]{
                                        m.getType().toShortString(), at.toShortString(), m.getState(), loaded(level, at) ? "" : "not ", m.chunksHeld()
                                    }
                                );
                        }
                    }
                }
            }
        }

        for (Su24mEntity jet : List.copyOf(Su24mEntity.LOADED)) {
            if (jet.fliesItself() && jet.level() instanceof ServerLevel levelx && !levelx.isPositionEntityTicking(jet.blockPosition())) {
                jet.tickByHand(levelx);
            }
        }
    }

    private static void carryRounds(boolean check) {
        for (Entity e : List.copyOf(CARRIED.keySet())) {
            if (!e.isRemoved() && e.level() instanceof ServerLevel level) {
                Integer seen = CARRIED.get(e);
                if (seen != null && seen == e.tickCount) {
                    BlockPos at = e.blockPosition();
                    if (loaded(level, at)) {
                        level.tickNonPassenger(e);
                    } else if (e instanceof MunitionChunkLoader.Carried c && c.fliesFree()) {
                        e.setOldPosAndRot();
                        e.tickCount++;
                        e.tick();
                    }

                    CARRIED.put(e, e.tickCount);
                    if (check && e instanceof MunitionChunkLoader.Carried c && !c.fliesFree() && !level.isPositionEntityTicking(at)) {
                        c.refreshChunks(level);
                    }
                } else {
                    CARRIED.put(e, e.tickCount);
                }
            } else {
                CARRIED.remove(e);
            }
        }
    }

    int held() {
        return this.forced.size() + this.ahead.size() + this.far.size();
    }

    public static void clear() {
        letting.clear();
        waiting.clear();
        UnloadedTerrain.clear();
        guessed.clear();
        guessedLevel = null;
        AloftSaves.clear();
    }

    public interface Carried {
        void refreshChunks(ServerLevel var1);

        default boolean fliesFree() {
            return false;
        }
    }

    private record Letting(ServerLevel level, UUID owner, long chunk, int rings, boolean fullTicks) {
    }

    private record Waiting(ServerLevel level, UUID ticket, long[] chunks, Runnable then, long until, @Nullable UUID by) {
    }
}
