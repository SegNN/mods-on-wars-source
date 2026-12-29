package com.irondrone.entity;

import com.irondrone.IronDrone;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap.Types;

final class UnloadedTerrain {
    private static final int KEPT = 50000;
    private static final int PENDING = 512;
    static final int UNKNOWN = Integer.MIN_VALUE;
    private static final Map<ServerLevel, UnloadedTerrain.Heights> HEIGHTS = new WeakHashMap<>();
    private static final AtomicInteger PENDING_NOW = new AtomicInteger();
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Iron Drone terrain heights");
        t.setDaemon(true);
        t.setPriority(1);
        return t;
    });

    private UnloadedTerrain() {
    }

    static int heightAt(ServerLevel level, double x, double z) {
        int cx = Mth.floor(x) >> 4;
        int cz = Mth.floor(z) >> 4;
        long key = ChunkPos.asLong(cx, cz);
        UnloadedTerrain.Heights heights = HEIGHTS.computeIfAbsent(level, l -> new UnloadedTerrain.Heights());
        Integer h = heights.known().get(key);
        if (h != null) {
            return h;
        } else if (PENDING_NOW.get() < 512 && heights.pending().add(key)) {
            if (heights.known().size() >= 50000) {
                heights.known().clear();
            }

            PENDING_NOW.incrementAndGet();

            try {
                WORKER.execute(
                    () -> {
                        int made;
                        try {
                            made = level.getChunkSource()
                                .getGenerator()
                                .getBaseHeight((cx << 4) + 8, (cz << 4) + 8, Types.WORLD_SURFACE_WG, level, level.getChunkSource().randomState());
                        } catch (RuntimeException var8) {
                            made = level.getMinBuildHeight();
                            IronDrone.LOGGER.debug("No height off the generator at chunk {} {}", new Object[]{cx, cz, var8});
                        }

                        heights.known().put(key, made);
                        heights.pending().remove(key);
                        PENDING_NOW.decrementAndGet();
                    }
                );
            } catch (RejectedExecutionException var12) {
                heights.pending().remove(key);
                PENDING_NOW.decrementAndGet();
            }

            return Integer.MIN_VALUE;
        } else {
            return Integer.MIN_VALUE;
        }
    }

    static void clear() {
        HEIGHTS.clear();
    }

    private record Heights(Map<Long, Integer> known, Set<Long> pending) {
        Heights() {
            this(new ConcurrentHashMap<>(), ConcurrentHashMap.newKeySet());
        }
    }
}
