package com.irondrone.client.particle;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayDeque;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class SmokeExits {
    private static final int REACH = 16;
    private static final int DOWN = 3;
    private static final int CELLS = 1200;
    private static final int AHEAD = 4;
    private static final int KEEP = 40;
    private static final int BUDGET = 8;
    private static final Direction[] WAYS = new Direction[]{Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.DOWN};
    private static final Vec3 SHUT = new Vec3(Double.NaN, 0.0, 0.0);
    private static final Long2ObjectOpenHashMap<SmokeExits.Way> WAYS_OUT = new Long2ObjectOpenHashMap();
    private static ClientLevel was;
    private static long tick = Long.MIN_VALUE;
    private static int budget;

    private SmokeExits() {
    }

    @Nullable
    static Vec3 toward(ClientLevel level, double x, double y, double z, @Nullable Vec3 last) {
        long now = level.getGameTime();
        if (level != was) {
            WAYS_OUT.clear();
            was = level;
        }

        if (now != tick) {
            tick = now;
            budget = 8;
            if (WAYS_OUT.size() > 4096) {
                WAYS_OUT.clear();
            }
        }

        BlockPos start = BlockPos.containing(x, y, z);
        SmokeExits.Way way = (SmokeExits.Way)WAYS_OUT.get(start.asLong());
        if (way != null && way.until > now) {
            return way.to == SHUT ? null : way.to;
        } else if (budget <= 0) {
            return last;
        } else {
            budget--;
            Vec3 to = search(level, start);
            WAYS_OUT.put(start.asLong(), new SmokeExits.Way(to == null ? SHUT : to, now + 40L));
            return to;
        }
    }

    @Nullable
    private static Vec3 search(ClientLevel level, BlockPos start) {
        if (level.isLoaded(start) && !level.getBlockState(start).blocksMotion()) {
            long first = start.asLong();
            Long2LongOpenHashMap from = new Long2LongOpenHashMap();
            from.put(first, first);
            ArrayDeque<BlockPos> queue = new ArrayDeque<>();
            queue.add(start);

            while (!queue.isEmpty() && from.size() < 1200) {
                BlockPos p = queue.poll();

                for (Direction d : WAYS) {
                    BlockPos q = p.relative(d);
                    long k = q.asLong();
                    if (Math.abs(q.getX() - start.getX()) <= 16
                        && Math.abs(q.getZ() - start.getZ()) <= 16
                        && q.getY() - start.getY() <= 16
                        && start.getY() - q.getY() <= 3
                        && !from.containsKey(k)
                        && level.isLoaded(q)
                        && !level.getBlockState(q).blocksMotion()) {
                        from.put(k, p.asLong());
                        if (q.getY() >= level.getHeight(Types.MOTION_BLOCKING, q.getX(), q.getZ())) {
                            long[] path = new long[from.size()];
                            int n = 0;

                            for (long c = k; c != first; c = from.get(c)) {
                                path[n++] = c;
                            }

                            return Vec3.atCenterOf(BlockPos.of(path[Math.max(0, n - 4)]));
                        }

                        queue.add(q);
                    }
                }
            }

            return null;
        } else {
            return null;
        }
    }

    private record Way(Vec3 to, long until) {
    }
}
