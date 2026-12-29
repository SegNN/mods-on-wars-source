package store.frontpolemc.farsight;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.event.server.ServerStoppedEvent;

public final class BulletFarLoader {
    private static final TicketType<ChunkPos> BULLET_TICKET = TicketType.create("fpfarsight_bullet", Comparator.comparingLong(ChunkPos::toLong), 40);
    static volatile boolean enabled = true;
    private static volatile int bulletRange = 1024;
    private static volatile int bulletMargin = 64;
    private static volatile int chunksPerTick = 32;
    private static volatile int chunksMax = 512;
    private static volatile int lookahead = 3;
    private static volatile int waitLimit = 10;
    private static Class<?> bulletClass;
    private static Field bulletLifeField;
    private static final Map<ServerLevel, LevelState> LEVEL_STATES = new IdentityHashMap<>();
    private static long helpedCount;
    private static long steppedCount;
    private static long loadedChunksCount;
    private static long waitedCount;
    private static long expiredCount;
    private static long limitHitCount;
    private static long capDroppedCount;
    private static long taczErrorsCount;
    private static long lastLogAt;
    private static String lastSummary = "ещё не было";

    private BulletFarLoader() {
    }

    static void init(Properties props) {
        enabled = FarSightConfig.readBoolean(props, "bullets");
        bulletRange = FarSightConfig.readInt(props, "bulletRange", 128, 4096, 1024);
        bulletMargin = FarSightConfig.readInt(props, "bulletMargin", 8, 256, 64);
        chunksPerTick = FarSightConfig.readInt(props, "bulletChunksPerTick", 0, 512, 32);
        chunksMax = FarSightConfig.readInt(props, "bulletChunksMax", 0, 8192, 512);
        lookahead = FarSightConfig.readInt(props, "bulletLookahead", 1, 10, 3);
        waitLimit = FarSightConfig.readInt(props, "bulletWait", 0, 100, 10);

        try {
            bulletClass = Class.forName("com.tacz.guns.entity.EntityKineticBullet", false, BulletFarLoader.class.getClassLoader());
            bulletLifeField = bulletClass.getDeclaredField("life");
            bulletLifeField.setAccessible(true);
        } catch (RuntimeException | ReflectiveOperationException e) {
            bulletClass = null;
            bulletLifeField = null;
        }

        if (bulletClass == null) {
            FarSightConfig.LOG.info("[fpfarsight] пули: TACZ не найден — дальние пули не нужны");
            return;
        }

        FarSightConfig.LOG.info(
            "[fpfarsight] пули: {} — до {} блоков от выстрела, если впереди игрок в {} блоках от линии; чанков за тик {}, ждать до {} тиков",
            enabled ? "вкл" : "выкл",
            bulletRange,
            bulletMargin,
            chunksPerTick,
            waitLimit
        );
        MinecraftForge.EVENT_BUS.addListener(BulletFarLoader::onEntityJoinLevel);
        MinecraftForge.EVENT_BUS.addListener(BulletFarLoader::onLevelUnload);
        MinecraftForge.EVENT_BUS.addListener(BulletFarLoader::onLevelTick);
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> LEVEL_STATES.clear());
    }

    static boolean isTaczLoaded() {
        return bulletClass != null;
    }

    private static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (enabled && !event.loadedFromDisk() && event.getLevel() instanceof ServerLevel level) {
            Entity entity = event.getEntity();
            if (bulletClass.isInstance(entity)) {
                LevelState state = LEVEL_STATES.computeIfAbsent(level, ignored -> new LevelState());
                if (state.bullets.size() >= 4000) {
                    capDroppedCount++;
                } else {
                    state.bullets.add(new TrackedBullet(entity));
                }
            }
        }
    }

    private static void onLevelUnload(Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            LEVEL_STATES.remove(level);
        }
    }

    private static void onLevelTick(LevelTickEvent event) {
        if (event.phase != Phase.END || !(event.level instanceof ServerLevel level)) {
            return;
        }
        LevelState state = LEVEL_STATES.get(level);
        if (state == null) {
            return;
        }
        if (!enabled) {
            state.bullets.clear();
            return;
        }

        long now = level.getGameTime();
        int[] budgets = new int[]{chunksPerTick, 256};
        List<TrackedBullet> bullets = state.bullets;
        int writeIdx = 0;
        for (int i = 0; i < bullets.size(); i++) {
            TrackedBullet bullet = bullets.get(i);
            if (stepBullet(level, state, bullet, now, budgets)) {
                bullets.set(writeIdx++, bullet);
            }
        }
        bullets.subList(writeIdx, bullets.size()).clear();

        if (!state.loadedUntilTick.isEmpty()) {
            state.loadedUntilTick.long2LongEntrySet().removeIf(entry -> entry.getLongValue() < now);
        }
        logMinuteSummary();
    }

    private static boolean stepBullet(ServerLevel level, LevelState state, TrackedBullet tracked, long now, int[] budgets) {
        Entity bullet = tracked.entity;
        if (bullet.isRemoved() || bullet.level() != level) {
            return false;
        }
        boolean tickedNormally = bullet.tickCount != tracked.lastTickCount;
        tracked.lastTickCount = bullet.tickCount;
        if (tickedNormally) {
            tracked.waitTicks = 0;
        }

        Vec3 vel = bullet.getDeltaMovement();
        double vx = vel.x;
        double vz = vel.z;
        double horizSpeed = Math.sqrt(vx * vx + vz * vz);
        if (horizSpeed < 2.0) {
            return false;
        }

        int lifeLeft = getRemainingLife(bullet);
        double x = bullet.getX();
        double z = bullet.getZ();
        double maxTravel = Math.min(horizSpeed * lifeLeft, bulletRange - Math.hypot(x - tracked.startX, z - tracked.startZ));
        if (lifeLeft <= 0 || maxTravel <= 0.0) {
            return false;
        }

        double dirX = vx / horizSpeed;
        double dirZ = vz / horizSpeed;
        double lookDistance = Math.min(maxTravel, horizSpeed * lookahead);
        ServerChunkCache chunkCache = level.getChunkSource();
        if (tickedNormally && isChunkLoaded(chunkCache, x + dirX * lookDistance, z + dirZ * lookDistance)) {
            return true;
        }

        if (now - tracked.lastTargetScanTick >= 5L) {
            tracked.hasPlayerTarget = hasPlayerAhead(level, x, z, dirX, dirZ, maxTravel);
            tracked.lastTargetScanTick = now;
        }
        if (!tracked.hasPlayerTarget) {
            return tickedNormally;
        }

        enqueueChunksAhead(level, state, chunkCache, x, z, x + dirX * lookDistance, z + dirZ * lookDistance, now, budgets);
        if (tickedNormally) {
            return true;
        }

        if (budgets[1] > 0 && areStepChunksLoaded(state, chunkCache, x, z, x + vx, z + vz)) {
            budgets[1]--;
            tracked.waitTicks = 0;
            try {
                level.tickNonPassenger(bullet);
            } catch (LinkageError | RuntimeException e) {
                if (taczErrorsCount++ == 0L) {
                    FarSightConfig.LOG.warn("[fpfarsight] пули: ошибка в тике пули TACZ вне зоны игроков — пуля убрана", e);
                }
                bullet.discard();
                return false;
            }

            tracked.lastTickCount = bullet.tickCount;
            steppedCount++;
            if (!tracked.helped) {
                tracked.helped = true;
                helpedCount++;
            }
            return !bullet.isRemoved();
        }

        if (++tracked.waitTicks > waitLimit) {
            bullet.discard();
            expiredCount++;
            return false;
        }
        waitedCount++;
        return true;
    }

    private static int getRemainingLife(Entity bullet) {
        try {
            return bulletLifeField.getInt(bullet) - 1 - bullet.tickCount;
        } catch (RuntimeException | IllegalAccessException e) {
            return 40;
        }
    }

    private static boolean hasPlayerAhead(ServerLevel level, double originX, double originZ, double dirX, double dirZ, double maxDistance) {
        double marginSqr = (double)bulletMargin * bulletMargin;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            double dx = player.getX() - originX;
            double dz = player.getZ() - originZ;
            double forward = dx * dirX + dz * dirZ;
            if (forward >= 16.0 && forward <= maxDistance + bulletMargin && dx * dx + dz * dz - forward * forward <= marginSqr) {
                return true;
            }
        }
        return false;
    }

    private static boolean isChunkLoaded(ServerChunkCache chunkCache, double x, double z) {
        return chunkCache.getChunkNow((int)Math.floor(x) >> 4, (int)Math.floor(z) >> 4) != null;
    }

    private static boolean areStepChunksLoaded(LevelState state, ServerChunkCache chunkCache, double x0, double z0, double x1, double z1) {
        long[] chunkBuf = state.rayBuffer;
        int count = traceChunks(x0, z0, x1, z1, chunkBuf);
        if (count >= chunkBuf.length) {
            return false;
        }
        for (int i = 0; i < count; i++) {
            if (chunkCache.getChunkNow(ChunkPos.getX(chunkBuf[i]), ChunkPos.getZ(chunkBuf[i])) == null) {
                return false;
            }
        }
        return true;
    }

    private static void enqueueChunksAhead(
        ServerLevel level, LevelState state, ServerChunkCache chunkCache, double x0, double z0, double x1, double z1, long now, int[] budgets
    ) {
        long[] chunkBuf = state.rayBuffer;
        int count = Math.min(traceChunks(x0, z0, x1, z1, chunkBuf), chunkBuf.length);
        for (int i = 0; i < count; i++) {
            long key = chunkBuf[i];
            if (state.loadedUntilTick.get(key) <= now) {
                int cx = ChunkPos.getX(key);
                int cz = ChunkPos.getZ(key);
                if (chunkCache.getChunkNow(cx, cz) == null) {
                    ChunkPos pos = new ChunkPos(cx, cz);
                    if (level.getWorldBorder().isWithinBounds(pos)) {
                        if (budgets[0] <= 0 || state.loadedUntilTick.size() >= chunksMax) {
                            limitHitCount++;
                            return;
                        }
                        budgets[0]--;
                        chunkCache.addRegionTicket(BULLET_TICKET, pos, 0, pos);
                        state.loadedUntilTick.put(key, now + 40L);
                        loadedChunksCount++;
                    }
                }
            }
        }
    }

    static int traceChunks(double x0, double z0, double x1, double z1, long[] out) {
        int cx = (int)Math.floor(x0) >> 4;
        int cz = (int)Math.floor(z0) >> 4;
        int tx = (int)Math.floor(x1) >> 4;
        int tz = (int)Math.floor(z1) >> 4;
        double dx = x1 - x0;
        double dz = z1 - z0;
        int sx = Double.compare(dx, 0.0);
        int sz = Double.compare(dz, 0.0);
        double tDeltaX = sx == 0 ? Double.POSITIVE_INFINITY : 16.0 / Math.abs(dx);
        double tDeltaZ = sz == 0 ? Double.POSITIVE_INFINITY : 16.0 / Math.abs(dz);
        double tMaxX = sx == 0 ? Double.POSITIVE_INFINITY : (sx > 0 ? (cx + 1) * 16.0 - x0 : x0 - cx * 16.0) / Math.abs(dx);
        double tMaxZ = sz == 0 ? Double.POSITIVE_INFINITY : (sz > 0 ? (cz + 1) * 16.0 - z0 : z0 - cz * 16.0) / Math.abs(dz);

        int count = 0;
        for (out[count++] = ChunkPos.asLong(cx, cz); (cx != tx || cz != tz) && count < out.length; out[count++] = ChunkPos.asLong(cx, cz)) {
            if (tMaxX < tMaxZ) {
                cx += sx;
                tMaxX += tDeltaX;
            } else {
                cz += sz;
                tMaxZ += tDeltaZ;
            }
        }
        return cx == tx && cz == tz ? count : out.length;
    }

    private static void logMinuteSummary() {
        long now = System.currentTimeMillis();
        if (now - lastLogAt >= 60000L) {
            if (lastLogAt != 0L) {
                lastSummary = String.format(
                    "помогли %d пулям, подвинуто %d раз, загружено чанков %d, ждали %d раз, не дождались %d, упёрлись в лимит чанков %d, не взяли (сторож) %d, ошибок TACZ %d",
                    helpedCount,
                    steppedCount,
                    loadedChunksCount,
                    waitedCount,
                    expiredCount,
                    limitHitCount,
                    capDroppedCount,
                    taczErrorsCount
                );
                if (helpedCount + loadedChunksCount + expiredCount + limitHitCount + capDroppedCount + taczErrorsCount > 0L) {
                    FarSightConfig.LOG.info("[fpfarsight] пули за минуту: {}", lastSummary);
                }
            }
            taczErrorsCount = 0L;
            capDroppedCount = 0L;
            limitHitCount = 0L;
            expiredCount = 0L;
            waitedCount = 0L;
            loadedChunksCount = 0L;
            steppedCount = 0L;
            helpedCount = 0L;
            lastLogAt = now;
        }
    }

    static String statusText() {
        int active = 0;
        for (LevelState state : LEVEL_STATES.values()) {
            active += state.bullets.size();
        }
        return (enabled ? "вкл" : "выкл") + "; сейчас следим за " + active + "; за прошлую минуту: " + lastSummary;
    }

    private static final class LevelState {
        final ArrayList<TrackedBullet> bullets = new ArrayList<>();
        final Long2LongOpenHashMap loadedUntilTick = new Long2LongOpenHashMap();
        final long[] rayBuffer = new long[64];
    }

    private static final class TrackedBullet {
        final Entity entity;
        final double startX;
        final double startZ;
        int lastTickCount;
        int waitTicks;
        boolean hasPlayerTarget;
        boolean helped;
        long lastTargetScanTick = -1000L;

        TrackedBullet(Entity entity) {
            this.entity = entity;
            this.startX = entity.getX();
            this.startZ = entity.getZ();
            this.lastTickCount = entity.tickCount;
        }
    }
}
