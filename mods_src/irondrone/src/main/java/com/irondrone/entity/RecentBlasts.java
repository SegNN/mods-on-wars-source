package com.irondrone.entity;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

final class RecentBlasts {
    private final Map<ServerLevel, ArrayDeque<RecentBlasts.Blast>> byLevel = new WeakHashMap<>();
    private final int ticks;

    RecentBlasts(int ticks) {
        this.ticks = ticks;
    }

    boolean covered(ServerLevel level, Vec3 at, float power, double near) {
        long now = level.getGameTime();
        ArrayDeque<RecentBlasts.Blast> blasts = this.byLevel.computeIfAbsent(level, l -> new ArrayDeque<>());

        while (!blasts.isEmpty() && (now - blasts.peekFirst().time() > this.ticks || blasts.peekFirst().time() > now)) {
            blasts.pollFirst();
        }

        for (RecentBlasts.Blast b : blasts) {
            if (b.power() >= power && b.at().distanceToSqr(at) <= near * near) {
                return true;
            }
        }

        blasts.addLast(new RecentBlasts.Blast(at, power, now));
        return false;
    }

    private record Blast(Vec3 at, float power, long time) {
    }
}
