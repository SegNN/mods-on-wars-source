package com.irondrone.mission;

import com.irondrone.entity.AirDefence;
import com.irondrone.entity.AirDefenceWatch;
import com.irondrone.entity.Artillery;
import com.irondrone.entity.Ballistics;
import com.irondrone.entity.CommandPostEntity;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.HimarsEntity;
import com.irondrone.entity.HimarsRocketEntity;
import com.irondrone.entity.JetAutopilot;
import com.irondrone.entity.Markings;
import com.irondrone.entity.MunitionChunkLoader;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.SiteChunks;
import com.irondrone.entity.Stores;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.item.ManpadsItem;
import com.irondrone.network.FarDronesPayload;
import com.irondrone.network.LaunchPayload;
import com.irondrone.network.Nearest;
import com.irondrone.network.SitesPayload;
import com.irondrone.network.TrackPayload;
import com.irondrone.registry.ModEntities;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

public final class SalvoScheduler {
    private static final Set<Vec3> guessed = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final int TRACK_INTERVAL = 10;
    private static final Set<UUID> tracked = new HashSet<>();
    private static final double NEPTUNE_STAND = 2.0;

    private SalvoScheduler() {
    }

    public static void schedule(SalvoScheduler.Launch launch) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            SalvoScheduler.Queue queue = SalvoScheduler.Queue.get(server);
            queue.pending.add(new SalvoScheduler.Queue.Waiting(launch, guessed.contains(launch.target())));
            queue.setDirty();
        }
    }

    public static void guessedTarget(Vec3 target) {
        guessed.add(target);
    }

    public static void onServerTick(Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 10 == 0) {
            sendTracks(server);
            sendSites(server);
        }

        guessed.clear();
        SalvoScheduler.Queue queue = SalvoScheduler.Queue.get(server);
        if (!queue.pending.isEmpty()) {
            List<SalvoScheduler.Queue.Waiting> due = new ArrayList<>();
            Iterator<SalvoScheduler.Queue.Waiting> it = queue.pending.iterator();

            while (it.hasNext()) {
                SalvoScheduler.Queue.Waiting w = it.next();
                ServerLevel level = server.getLevel(w.launch().dimension());
                if (level == null || level.getGameTime() >= w.launch().time()) {
                    it.remove();
                    queue.setDirty();
                    if (level != null) {
                        due.add(w);
                    }
                }
            }

            for (SalvoScheduler.Queue.Waiting w : due) {
                fire(server.getLevel(w.launch().dimension()), w.launch(), w.guessed());
            }
        }
    }

    public static void onServerStopping(ServerStoppingEvent event) {
        guessed.clear();
        tracked.clear();
        GuidedMunition.TRACKED.clear();
        LaunchPayload.clear();
        OrionCamera.clear();
        ManpadsItem.clear();
        AirDefence.LOADED.clear();
        CommandPostEntity.LOADED.clear();
        Ballistics.clear();
        MunitionChunkLoader.clear();
        AirDefenceWatch.clear();
        Supplies.clear();
        FarDronesPayload.clear();
        SiteChunks.clear();
        KillLog.onServerStopping();
    }

    private static void sendSites(MinecraftServer server) {
        AirDefenceSites saved = AirDefenceSites.get(server);
        Map<UUID, AirDefence> live = new HashMap<>();

        for (AirDefence d : List.copyOf(AirDefence.LOADED)) {
            if (!d.entity().isRemoved()) {
                saved.update(d);
                live.put(d.entity().getUUID(), d);
            }
        }

        for (Artillery a : List.copyOf(Artillery.LOADED)) {
            Entity e = (Entity)a;
            if (!e.isRemoved() && !a.isWreck()) {
                saved.update(e, a.siteKind(), a.rounds(), a.owner(), (float)a.maxRange(), a.stowed() ? 0 : 1);
            }
        }

        long now = server.overworld().getGameTime();

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            List<SitesPayload.Site> sites = new ArrayList<>();

            for (AirDefenceSites.Site s : saved.all()) {
                if (s.dimension() == player.level().dimension()) {
                    if (!Squads.allied(server, player.getUUID(), s.owner())) {
                        AirDefenceSites.Spotted seen = saved.spotted(player.getUUID(), s.uuid());
                        if (seen != null) {
                            sites.add(
                                new SitesPayload.Site(
                                    s.uuid().hashCode(),
                                    seen.kind(),
                                    (float)seen.x(),
                                    (float)seen.z(),
                                    seen.bearing(),
                                    (short)0,
                                    (byte)0,
                                    false,
                                    false,
                                    (int)Math.max(0L, (now - seen.time()) / 20L),
                                    seen.heading()
                                )
                            );
                        }
                    } else {
                        AirDefence dx = live.get(s.uuid());
                        sites.add(
                            new SitesPayload.Site(
                                s.uuid().hashCode(),
                                s.kind(),
                                (float)s.x(),
                                (float)s.z(),
                                s.bearing(),
                                (short)s.ammo(),
                                (byte)s.mode(),
                                dx != null && dx.operator() != null,
                                true,
                                -1,
                                dx != null ? dx.entity().getYRot() : s.heading(),
                                dx != null ? dx.reserve() : s.reserve()
                            )
                        );
                    }
                }
            }

            for (Entry<UUID, AirDefenceSites.Spotted> e : saved.spottedBy(player.getUUID()).entrySet()) {
                AirDefenceSites.Spotted seen = e.getValue();
                if (seen.kind() == 10 && seen.dimension() == player.level().dimension()) {
                    sites.add(
                        new SitesPayload.Site(
                            e.getKey().hashCode(),
                            seen.kind(),
                            (float)seen.x(),
                            (float)seen.z(),
                            seen.bearing(),
                            (short)0,
                            (byte)0,
                            false,
                            false,
                            (int)Math.max(0L, (now - seen.time()) / 20L),
                            seen.heading()
                        )
                    );
                }
            }

            PacketDistributor.sendToPlayer(
                player, new SitesPayload(Nearest.cut(sites, 256, player, SitesPayload.Site::x, SitesPayload.Site::z)), new CustomPacketPayload[0]
            );
        }
    }

    private static void sendTracks(MinecraftServer server) {
        Map<ResourceKey<Level>, Map<UUID, List<TrackPayload.Track>>> byWorld = new HashMap<>();

        for (GuidedMunition m : List.copyOf(GuidedMunition.TRACKED)) {
            if (!m.isRemoved() && m.ownerId() != null) {
                byWorld.computeIfAbsent(m.level().dimension(), k -> new HashMap<>())
                    .computeIfAbsent(m.ownerId(), k -> new ArrayList<>())
                    .add(
                        new TrackPayload.Track(
                            m.getId(),
                            MunitionTypes.shown(m).id,
                            (float)m.getX(),
                            (float)m.getY(),
                            (float)m.getZ(),
                            m.getYRot(),
                            (byte)m.getState().ordinal(),
                            (float)m.target().x,
                            (float)m.target().z
                        )
                    );
            }
        }

        for (ServerLevel level : server.getAllLevels()) {
            for (HimarsRocketEntity r : HimarsRocketEntity.ballistic(level)) {
                if (r.ownerId() != null) {
                    Vec3 to = r.aimedAt();
                    byWorld.computeIfAbsent(level.dimension(), k -> new HashMap<>())
                        .computeIfAbsent(r.ownerId(), k -> new ArrayList<>())
                        .add(
                            new TrackPayload.Track(
                                r.getId(),
                                r.iskander() ? "iskander" : "atacms",
                                (float)r.getX(),
                                (float)r.getY(),
                                (float)r.getZ(),
                                r.getYRot(),
                                (byte)(r.getDeltaMovement().y < 0.0 ? GuidedMunition.State.FALLING : GuidedMunition.State.CRUISE).ordinal(),
                                (float)to.x,
                                (float)to.z
                            )
                        );
                }
            }
        }

        Set<UUID> next = new HashSet<>();

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            List<TrackPayload.Track> theirs = new ArrayList<>();

            for (Entry<UUID, List<TrackPayload.Track>> e : byWorld.getOrDefault(player.level().dimension(), Map.of()).entrySet()) {
                if (Squads.allied(server, player.getUUID(), e.getKey())) {
                    theirs.addAll(e.getValue());
                }
            }

            if (!theirs.isEmpty()) {
                next.add(player.getUUID());
            }

            if (!theirs.isEmpty() || tracked.contains(player.getUUID())) {
                PacketDistributor.sendToPlayer(
                    player, new TrackPayload(Nearest.cut(theirs, 512, player, TrackPayload.Track::x, TrackPayload.Track::z)), new CustomPacketPayload[0]
                );
            }
        }

        tracked.clear();
        tracked.addAll(next);
    }

    private static void fireBallistic(ServerLevel level, SalvoScheduler.Launch l) {
        boolean iskander = l.type() == MunitionTypes.ISKANDER;
        Vec3 site = ground(level, l.site());
        double cep = (iskander ? 6 : 8) / 1.1774;
        RandomSource r = level.random;
        Vec3 target = l.target().add(Mth.clamp(r.nextGaussian(), -3.0, 3.0) * cep, 0.0, Mth.clamp(r.nextGaussian(), -3.0, 3.0) * cep);
        Vec3 flat = new Vec3(target.x - site.x, 0.0, target.z - site.z);
        flat = flat.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : flat.normalize();
        Vec3 dir = iskander ? new Vec3(0.0, 1.0, 0.0) : flat.scale(Math.cos(Math.PI / 4)).add(0.0, Math.sin(Math.PI / 4), 0.0);
        Vec3 from = site.add(0.0, iskander ? 3.4 : 2.5, 0.0);
        HimarsRocketEntity.launch(
            level,
            iskander ? (EntityType)ModEntities.ISKANDER_MISSILE.get() : (EntityType)ModEntities.ATACMS.get(),
            from,
            dir,
            target,
            iskander ? HimarsEntity.Ammo.ISKANDER : HimarsEntity.Ammo.ATACMS,
            l.owner(),
            Float.NaN
        );
    }

    private static boolean fireNeptune(ServerLevel level, SalvoScheduler.Launch l, boolean guessedTarget) {
        if (!MunitionChunkLoader.loaded(level, BlockPos.containing(l.site()))) {
            return false;
        } else {
            Vec3 site = ground(level, l.site());
            GuidedMunition missile = (GuidedMunition)l.type().entity().create(level);
            if (missile == null) {
                return true;
            } else {
                float pitch = (float)(-Math.toDegrees(Math.atan(missile.spec().launchClimb())));
                missile.moveTo(site.x, site.y + 2.0, site.z, l.yaw(), pitch);
                if (!level.addFreshEntity(missile)) {
                    return true;
                } else {
                    missile.launch(l.route(), l.target(), l.altitude(), l.owner());
                    if (guessedTarget) {
                        missile.guessedTarget();
                    }

                    return true;
                }
            }
        }
    }

    private static void fire(ServerLevel level, SalvoScheduler.Launch l, boolean guessedTarget) {
        if (l.type() != null && l.type().group() == MunitionTypes.Group.BALLISTIC) {
            fireBallistic(level, l);
        } else if (l.type() != MunitionTypes.NEPTUNE || l.existing() != null || !fireNeptune(level, l, guessedTarget)) {
            if (l.type() != null && l.type().jet()) {
                Su24mEntity.sendOff(
                    level,
                    l.type(),
                    l.owner(),
                    ground(level, l.site()),
                    l.yaw(),
                    l.route(),
                    l.target(),
                    l.altitude(),
                    l.stores(),
                    l.aims(),
                    l.speed(),
                    JetAutopilot.Mission.values()[Mth.clamp(l.mission(), 0, JetAutopilot.Mission.values().length - 1)],
                    l.markings()
                );
            } else if (l.existing() != null) {
                MunitionChunkLoader.whenLoaded(level, List.of(BlockPos.containing(l.site())), () -> {
                    if (level.getEntity(l.existing()) instanceof GuidedMunition m && m.isIdle()) {
                        m.launch(l.route(), l.target(), l.altitude(), l.owner());
                        if (guessedTarget) {
                            m.guessedTarget();
                        }
                    }
                });
            } else {
                Vec3 site = ground(level, l.site());
                GuidedMunition munition = (GuidedMunition)l.type().entity().create(level);
                if (munition != null) {
                    munition.moveTo(site.x, munition.aloftY(site.x, site.y, site.z, l.altitude()), site.z, l.yaw(), 0.0F);
                    if (level.addFreshEntity(munition)) {
                        if (munition instanceof Stores.Carrier carrier) {
                            for (MunitionTypes kind : l.stores()) {
                                Stores.hang(carrier, kind);
                            }
                        }

                        MunitionChunkLoader.offLand(munition);
                        munition.launchAloft(l.route(), l.target(), l.altitude(), l.owner());
                        if (guessedTarget) {
                            munition.guessedTarget();
                        }
                    }
                }
            }
        }
    }

    private static Vec3 ground(ServerLevel level, Vec3 site) {
        int x = (int)Math.floor(site.x);
        int z = (int)Math.floor(site.z);
        return new Vec3(site.x, MunitionChunkLoader.groundNow(level, x, z), site.z);
    }

    public record Launch(
        ResourceKey<Level> dimension,
        long time,
        @Nullable UUID owner,
        @Nullable MunitionTypes type,
        @Nullable UUID existing,
        Vec3 site,
        float yaw,
        List<Vec3> route,
        Vec3 target,
        int altitude,
        List<MunitionTypes> stores,
        int speed,
        int mission,
        List<BlockPos> aims,
        Markings markings
    ) {
        public Launch(
            ResourceKey<Level> dimension,
            long time,
            @Nullable UUID owner,
            @Nullable MunitionTypes type,
            @Nullable UUID existing,
            Vec3 site,
            float yaw,
            List<Vec3> route,
            Vec3 target,
            int altitude
        ) {
            this(dimension, time, owner, type, existing, site, yaw, route, target, altitude, List.of(), 0, 0, List.of(), Markings.EMPTY);
        }
    }

    private static final class Queue extends SavedData {
        private static final String NAME = "irondrone_salvos";
        private final List<SalvoScheduler.Queue.Waiting> pending = new ArrayList<>();
        private static final long NO_AIM = Long.MIN_VALUE;

        static SalvoScheduler.Queue get(MinecraftServer server) {
            return (SalvoScheduler.Queue)server.overworld()
                .getDataStorage()
                .computeIfAbsent(new Factory<>(SalvoScheduler.Queue::new, SalvoScheduler.Queue::load, null), "irondrone_salvos");
        }

        private static SalvoScheduler.Queue load(CompoundTag tag, Provider registries) {
            SalvoScheduler.Queue queue = new SalvoScheduler.Queue();

            for (Tag e : tag.getList("Launches", 10)) {
                CompoundTag t = (CompoundTag)e;
                ResourceLocation dimension = ResourceLocation.tryParse(t.getString("Dimension"));
                MunitionTypes type = kind(t.getString("Type"));
                UUID existing = t.hasUUID("Existing") ? t.getUUID("Existing") : null;
                if (dimension != null && (type != null || existing != null)) {
                    List<Vec3> route = new ArrayList<>();

                    for (Tag point : t.getList("Route", 10)) {
                        route.add(vec((CompoundTag)point));
                    }

                    List<MunitionTypes> stores = new ArrayList<>();

                    for (Tag store : t.getList("Stores", 8)) {
                        MunitionTypes kind = kind(store.getAsString());
                        if (kind != null) {
                            stores.add(kind);
                        }
                    }

                    List<BlockPos> aims = new ArrayList<>();

                    for (long aim : t.getLongArray("Aims")) {
                        aims.add(aim == Long.MIN_VALUE ? null : BlockPos.of(aim));
                    }

                    queue.pending
                        .add(
                            new SalvoScheduler.Queue.Waiting(
                                new SalvoScheduler.Launch(
                                    ResourceKey.create(Registries.DIMENSION, dimension),
                                    t.getLong("Time"),
                                    t.hasUUID("Owner") ? t.getUUID("Owner") : null,
                                    type,
                                    existing,
                                    vec(t.getCompound("Site")),
                                    t.getFloat("Yaw"),
                                    route,
                                    vec(t.getCompound("Target")),
                                    t.getInt("Altitude"),
                                    stores,
                                    t.getInt("Speed"),
                                    t.getInt("Mission"),
                                    aims,
                                    Markings.load(t.getCompound("Markings"))
                                ),
                                t.getBoolean("Guessed")
                            )
                        );
                }
            }

            return queue;
        }

        public CompoundTag save(CompoundTag tag, Provider registries) {
            ListTag list = new ListTag();

            for (SalvoScheduler.Queue.Waiting w : this.pending) {
                SalvoScheduler.Launch l = w.launch();
                CompoundTag t = new CompoundTag();
                t.putString("Dimension", l.dimension().location().toString());
                t.putLong("Time", l.time());
                if (l.owner() != null) {
                    t.putUUID("Owner", l.owner());
                }

                if (l.type() != null) {
                    t.putString("Type", l.type().name());
                }

                if (l.existing() != null) {
                    t.putUUID("Existing", l.existing());
                }

                t.put("Site", tag(l.site()));
                t.putFloat("Yaw", l.yaw());
                ListTag route = new ListTag();
                l.route().forEach(point -> route.add(tag(point)));
                t.put("Route", route);
                t.put("Target", tag(l.target()));
                t.putInt("Altitude", l.altitude());
                ListTag stores = new ListTag();
                l.stores().forEach(kind -> stores.add(StringTag.valueOf(kind.name())));
                t.put("Stores", stores);
                t.putInt("Speed", l.speed());
                t.putInt("Mission", l.mission());
                t.putLongArray("Aims", l.aims().stream().mapToLong(aim -> aim == null ? Long.MIN_VALUE : aim.asLong()).toArray());
                if (!l.markings().isEmpty()) {
                    t.put("Markings", l.markings().save());
                }

                t.putBoolean("Guessed", w.guessed());
                list.add(t);
            }

            tag.put("Launches", list);
            return tag;
        }

        @Nullable
        private static MunitionTypes kind(String name) {
            for (MunitionTypes type : MunitionTypes.values()) {
                if (type.name().equals(name)) {
                    return type;
                }
            }

            return null;
        }

        private static CompoundTag tag(Vec3 v) {
            CompoundTag t = new CompoundTag();
            t.putDouble("X", v.x);
            t.putDouble("Y", v.y);
            t.putDouble("Z", v.z);
            return t;
        }

        private static Vec3 vec(CompoundTag t) {
            return new Vec3(t.getDouble("X"), t.getDouble("Y"), t.getDouble("Z"));
        }

        private record Waiting(SalvoScheduler.Launch launch, boolean guessed) {
        }
    }
}
