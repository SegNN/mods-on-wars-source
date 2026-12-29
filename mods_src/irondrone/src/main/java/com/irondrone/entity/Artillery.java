package com.irondrone.entity;

import com.google.common.collect.MapMaker;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public interface Artillery {
    Set<Artillery> LOADED = Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());
    double PROBABLE = 0.6745;
    double LEAST_ERROR = 2.0;
    double MISSION_ERROR = 0.6;
    double PATCH = 5.0;
    int[] AREAS = new int[]{25, 50, 75, 100, 150, 200, 300};
    int DEFAULT_AREA_STEP = 3;
    int MAX_AREA = 300;
    int RANGING = 0;
    double FIRST_MISS = 40.0;
    double ADJUST = 0.4;
    double CORRECTION_ERROR = 1.5;
    double SAME_TARGET = 50.0;

    byte siteKind();

    @Nullable
    UUID owner();

    String panelName();

    double minRange();

    double maxRange();

    double[] spread(double var1);

    static double[] patch(double far, double rangeError, double deflectionError) {
        return new double[]{5.0 * (rangeError * far + 2.0), 5.0 * (deflectionError * far + 2.0)};
    }

    static Vec3 fall(RandomSource random, Vec3 from, Vec3 aim, double rangeError, double deflectionError, double offsetAlong, double offsetAcross) {
        double far = Math.hypot(aim.x - from.x, aim.z - from.z);
        double lx = far < 0.001 ? 0.0 : (aim.x - from.x) / far;
        double lz = far < 0.001 ? 1.0 : (aim.z - from.z) / far;
        double along = (offsetAlong + Mth.clamp(random.nextGaussian(), -4.0, 4.0)) * (rangeError * far + 2.0) / 0.6745;
        double across = (offsetAcross + Mth.clamp(random.nextGaussian(), -4.0, 4.0)) * (deflectionError * far + 2.0) / 0.6745;
        return aim.add(lx * along - lz * across, 0.0, lz * along + lx * across);
    }

    static Vec3 inArea(RandomSource random, Vec3 aim, double area) {
        double r = area * Math.sqrt(random.nextDouble());
        double a = random.nextDouble() * Math.PI * 2.0;
        return aim.add(Math.cos(a) * r, 0.0, Math.sin(a) * r);
    }

    double flightSeconds(double var1);

    int rounds();

    int capacity();

    boolean loaded(int var1);

    int slotColumns();

    int maxSalvo();

    @Nullable
    String ammoKey();

    boolean loading();

    String stanceKey();

    boolean stowed();

    boolean order(Player var1, @Nullable BlockPos var2, int var3, int var4);

    boolean isWreck();

    public static final class Ranging {
        @Nullable
        private Vec3 target;
        private double missX;
        private double missZ;

        public void aimAt(Vec3 at, RandomSource random) {
            if (this.target == null || Math.hypot(at.x - this.target.x, at.z - this.target.z) > 50.0) {
                double a = random.nextDouble() * Math.PI * 2.0;
                double r = 40.0 * (0.5 + 0.5 * random.nextDouble());
                this.missX = Math.cos(a) * r;
                this.missZ = Math.sin(a) * r;
            }

            this.target = at;
        }

        public Vec3 next(Vec3 aim, RandomSource random) {
            Vec3 at = aim.add(this.missX, 0.0, this.missZ);
            this.missX = this.missX * 0.4 + random.nextGaussian() * 1.5;
            this.missZ = this.missZ * 0.4 + random.nextGaussian() * 1.5;
            return at;
        }
    }
}
