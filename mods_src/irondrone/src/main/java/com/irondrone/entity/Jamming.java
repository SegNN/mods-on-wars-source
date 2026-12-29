package com.irondrone.entity;

import com.google.common.collect.MapMaker;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class Jamming {
    public static final double REFERENCE = 300.0;
    public static final float LOST = 0.7F;
    public static final float NOISY = 0.25F;
    private static final double HORIZON = 2.0;
    private static final Set<Jamming.Jammer> PLACED = Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());
    private static final Map<Player, Jamming.Beam> HELD = new WeakHashMap<>();

    private Jamming() {
    }

    public static void add(Jamming.Jammer jammer) {
        PLACED.add(jammer);
    }

    public static void remove(Jamming.Jammer jammer) {
        PLACED.remove(jammer);
    }

    public static void held(Player player, Vec3 from, Vec3 dir, double linkReach, double gnssReach, double halfWidth) {
        HELD.put(
            player,
            new Jamming.Beam(
                player.level(), from, dir.normalize(), linkReach, gnssReach, Math.cos(halfWidth * (float) (Math.PI / 180.0)), player.level().getGameTime() + 3L
            )
        );
    }

    public static boolean holding(Player player) {
        Jamming.Beam b = HELD.get(player);
        return b != null && b.jamming();
    }

    public static double link(Level level, Vec3 at, @Nullable Vec3 station, double hardness) {
        double flown = station == null ? 300.0 : Math.max(8.0, station.distanceTo(at));
        double worst = 0.0;

        for (Jamming.Jammer j : active(level)) {
            double reach = j.linkReach();
            double d = Math.max(1.0, j.jamOrigin().distanceTo(at));
            if (!(reach <= 0.0) && !(d > 2.0 * reach) && covers(j, at)) {
                double ratio = Mth.square(flown * reach / (300.0 * d)) * hardness;
                worst = Math.max(worst, Mth.clamp((ratio - 0.5) / 1.5, 0.0, 1.0));
            }
        }

        return worst;
    }

    public static double gnss(Level level, Vec3 at) {
        double worst = 0.0;

        for (Jamming.Jammer j : active(level)) {
            double reach = j.gnssReach();
            if (!(reach <= 0.0) && covers(j, at)) {
                double d = j.jamOrigin().distanceTo(at);
                worst = Math.max(worst, Mth.clamp((reach - d) / (0.3 * reach), 0.0, 1.0));
            }
        }

        return worst;
    }

    public static double lostRadius(double linkReach) {
        return linkReach / Math.sqrt(1.5499999821186066);
    }

    public static List<Jamming.Jammer> placed(Level level) {
        List<Jamming.Jammer> all = new ArrayList<>();

        for (Jamming.Jammer j : List.copyOf(PLACED)) {
            if (j.jamLevel() == level) {
                all.add(j);
            }
        }

        return all;
    }

    private static boolean covers(Jamming.Jammer j, Vec3 at) {
        Vec3 beam = j.beam();
        if (beam == null) {
            return true;
        } else {
            Vec3 to = at.subtract(j.jamOrigin());
            double length = to.length();
            return length < 0.001 || to.dot(beam) / length >= j.beamCos();
        }
    }

    private static List<Jamming.Jammer> active(Level level) {
        List<Jamming.Jammer> on = new ArrayList<>();

        for (Jamming.Jammer j : List.copyOf(PLACED)) {
            if (j.jamLevel() == level && j.jamming()) {
                on.add(j);
            }
        }

        HELD.values().removeIf(bx -> !bx.jamming() && bx.jamLevel().getGameTime() > bx.until() + 100L);

        for (Jamming.Beam b : HELD.values()) {
            if (b.jamLevel() == level && b.jamming()) {
                on.add(b);
            }
        }

        return on;
    }

    private record Beam(Level jamLevel, Vec3 jamOrigin, Vec3 beam, double linkReach, double gnssReach, double beamCos, long until) implements Jamming.Jammer {
        @Override
        public boolean jamming() {
            return this.jamLevel.getGameTime() <= this.until;
        }
    }

    public interface Jammer {
        Level jamLevel();

        Vec3 jamOrigin();

        boolean jamming();

        double linkReach();

        double gnssReach();

        @Nullable
        default Vec3 beam() {
            return null;
        }

        default double beamCos() {
            return -1.0;
        }

        @Nullable
        default UUID jamOwner() {
            return null;
        }

        default String jamKind() {
            return "";
        }

        default float jamYaw() {
            return 0.0F;
        }
    }
}
