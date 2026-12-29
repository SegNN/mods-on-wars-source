package com.irondrone.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class JetAutopilot {
    private static final double ORBIT = 350.0;
    private static final int FLY_LOITER = 6000;
    private static final double WAYPOINT = 160.0;
    private static final double HOME_RADIUS = 180.0;
    private static final double THREAT_SEEN = 1200.0;
    private static final double THREAT_NEAR = 450.0;
    private static final float BREAK = 1.0F;
    private static final double DEFAULT_CRUISE = 3.0555555555555554;
    private static final float LAUNCH_OFF = 20.0F;
    @Nullable
    final UUID owner;
    private final List<Vec3> route;
    private final Vec3 home;
    private Vec3 target;
    private final int altitude;
    private final double cruise;
    private JetAutopilot.Phase phase;
    private int leg;
    private int launchGap;
    private final JetAutopilot.Mission mission;
    private int loiterLeft;

    JetAutopilot(@Nullable UUID owner, List<Vec3> route, Vec3 target, Vec3 home, int altitude, double cruise, JetAutopilot.Mission mission) {
        this.mission = mission;
        this.loiterLeft = mission == JetAutopilot.Mission.FLY ? 6000 : 0;
        this.cruise = cruise > 0.0 ? cruise : 3.0555555555555554;
        this.owner = owner;
        this.route = List.copyOf(route);
        this.target = target;
        this.home = home;
        this.altitude = altitude;
        this.phase = route.isEmpty() ? this.onTarget() : JetAutopilot.Phase.ROUTE;
    }

    private JetAutopilot.Phase onTarget() {
        return this.mission == JetAutopilot.Mission.FLY ? JetAutopilot.Phase.LOITER : JetAutopilot.Phase.ATTACK;
    }

    void goTo(Vec3 spot) {
        this.target = spot;
        this.leg = this.route.size();
        this.phase = Math.hypot(spot.x - this.home.x, spot.z - this.home.z) < 270.0 ? JetAutopilot.Phase.HOME : JetAutopilot.Phase.LOITER;
        this.loiterLeft = 0;
    }

    boolean fireAt(Su24mEntity jet, Vec3 spot) {
        if (jet.missiles() != 0 && !(Math.hypot(spot.x - jet.getX(), spot.z - jet.getZ()) < 400.0)) {
            jet.autoLaunch(spot, this.owner);
            return true;
        } else {
            return false;
        }
    }

    public JetAutopilot.Phase phase() {
        return this.phase;
    }

    Vec3 home() {
        return this.home;
    }

    private Vec3 goal() {
        return switch (this.phase) {
            case ROUTE -> (Vec3)this.route.get(Math.min(this.leg, this.route.size() - 1));
            case ATTACK -> this.target;
            case HOME -> this.home;
            case LOITER -> this.target;
        };
    }

    @Nullable
    float[] steer(Su24mEntity jet) {
        ServerLevel level = (ServerLevel)jet.level();
        Vec3 at = jet.position();
        if (this.launchGap > 0) {
            this.launchGap--;
        }

        Vec3 goal = this.goal();
        double dx = goal.x - at.x;
        double dz = goal.z - at.z;
        double flat = Math.sqrt(dx * dx + dz * dz);
        switch (this.phase) {
            case ROUTE:
                if (flat < 160.0 && ++this.leg >= this.route.size()) {
                    this.phase = this.onTarget();
                }
                break;
            case ATTACK:
                float off = Mth.wrapDegrees(bearing(dx, dz) - jet.getYRot());
                if (jet.missiles() == 0) {
                    if (flat < 160.0) {
                        this.phase = JetAutopilot.Phase.HOME;
                    }
                } else if (flat < 640.0) {
                    this.phase = JetAutopilot.Phase.HOME;
                } else if (flat < jet.launchRange() && Math.abs(off) < 20.0F && this.launchGap == 0) {
                    jet.autoLaunch(this.target, this.owner, true);
                    this.launchGap = jet.launchGap();
                    if (jet.missiles() == 0) {
                        this.phase = JetAutopilot.Phase.HOME;
                    }
                }
                break;
            case HOME:
                if (flat < 180.0) {
                    jet.landHome(this.owner);
                    return null;
                }
                break;
            case LOITER:
                if (this.loiterLeft > 0 && flat < 560.0 && --this.loiterLeft == 0) {
                    this.phase = JetAutopilot.Phase.HOME;
                }
        }

        goal = this.goal();
        float yaw = bearing(goal.x - at.x, goal.z - at.z);
        double ox = at.x - this.target.x;
        double oz = at.z - this.target.z;
        double round = Math.sqrt(ox * ox + oz * oz);
        if (this.phase == JetAutopilot.Phase.LOITER && round < 560.0) {
            yaw = bearing(ox, oz) + 90.0F + (float)Mth.clamp((round - 350.0) / 350.0 * 60.0, -60.0, 60.0);
        }

        float throttle = Mth.clamp(jet.throttleFor(this.cruise) + (float)(this.cruise - jet.airspeed()) * 0.4F, 0.15F, 1.0F);
        StrelaMissileEntity threat = threat(level, jet);
        if (threat != null) {
            if (threat.heatSeeking()) {
                jet.flareKey = true;
            } else {
                jet.chaffKey = true;
            }

            Vec3 from = at.subtract(threat.position());
            if (from.lengthSqr() < 202500.0) {
                float away = bearing(from.x, from.z);
                float left = away + 90.0F;
                float right = away - 90.0F;
                yaw = Math.abs(Mth.wrapDegrees(left - jet.getYRot())) < Math.abs(Mth.wrapDegrees(right - jet.getYRot())) ? left : right;
                throttle = 1.0F;
            }
        }

        Vec3 fwd = Vec3.directionFromRotation(0.0F, jet.getYRot());
        double ground = Math.max(groundAt(level, at), Math.max(groundAt(level, at.add(fwd.scale(80.0))), groundAt(level, at.add(fwd.scale(180.0)))));
        double dy = ground + this.altitude - at.y;
        float pitch = (float)Mth.clamp(-dy * 0.5, -16.0, 14.0);
        return new float[]{yaw, pitch, throttle};
    }

    @Nullable
    private static StrelaMissileEntity threat(ServerLevel level, Su24mEntity jet) {
        StrelaMissileEntity nearest = null;
        double best = 1440000.0;

        for (StrelaMissileEntity m : List.copyOf(StrelaMissileEntity.FLYING)) {
            if (!m.isRemoved() && m.level() == level && m.targetId() == jet.getId()) {
                double d = m.distanceToSqr(jet);
                if (d < best) {
                    best = d;
                    nearest = m;
                }
            }
        }

        return nearest;
    }

    private static double groundAt(ServerLevel level, Vec3 p) {
        BlockPos b = BlockPos.containing(p);
        if (MunitionChunkLoader.loaded(level, b)) {
            return level.getHeight(Types.MOTION_BLOCKING, b.getX(), b.getZ());
        } else {
            int made = UnloadedTerrain.heightAt(level, b.getX(), b.getZ());
            return made == Integer.MIN_VALUE ? Double.NEGATIVE_INFINITY : made;
        }
    }

    private static float bearing(double dx, double dz) {
        return (float)(Mth.atan2(-dx, dz) * 180.0F / (float)Math.PI);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (this.owner != null) {
            tag.putUUID("Owner", this.owner);
        }

        ListTag points = new ListTag();

        for (Vec3 p : this.route) {
            CompoundTag t = new CompoundTag();
            t.putDouble("X", p.x);
            t.putDouble("Z", p.z);
            points.add(t);
        }

        tag.put("Route", points);
        put(tag, "Target", this.target);
        put(tag, "Home", this.home);
        tag.putInt("Altitude", this.altitude);
        tag.putDouble("Cruise", this.cruise);
        tag.putInt("Phase", this.phase.ordinal());
        tag.putInt("Leg", this.leg);
        tag.putInt("Mission", this.mission.ordinal());
        tag.putInt("LoiterLeft", this.loiterLeft);
        return tag;
    }

    static JetAutopilot load(CompoundTag tag) {
        List<Vec3> route = new ArrayList<>();
        ListTag points = tag.getList("Route", 10);

        for (int i = 0; i < points.size(); i++) {
            CompoundTag t = points.getCompound(i);
            route.add(new Vec3(t.getDouble("X"), 0.0, t.getDouble("Z")));
        }

        JetAutopilot a = new JetAutopilot(
            tag.hasUUID("Owner") ? tag.getUUID("Owner") : null,
            route,
            get(tag, "Target"),
            get(tag, "Home"),
            tag.getInt("Altitude"),
            tag.getDouble("Cruise"),
            JetAutopilot.Mission.values()[Mth.clamp(tag.getInt("Mission"), 0, JetAutopilot.Mission.values().length - 1)]
        );
        a.loiterLeft = tag.getInt("LoiterLeft");
        a.phase = JetAutopilot.Phase.values()[Mth.clamp(tag.getInt("Phase"), 0, JetAutopilot.Phase.values().length - 1)];
        a.leg = tag.getInt("Leg");
        if (a.phase == JetAutopilot.Phase.ROUTE && a.leg >= route.size()) {
            a.phase = a.onTarget();
        }

        return a;
    }

    private static void put(CompoundTag tag, String key, Vec3 p) {
        tag.putDouble(key + "X", p.x);
        tag.putDouble(key + "Y", p.y);
        tag.putDouble(key + "Z", p.z);
    }

    private static Vec3 get(CompoundTag tag, String key) {
        return new Vec3(tag.getDouble(key + "X"), tag.getDouble(key + "Y"), tag.getDouble(key + "Z"));
    }

    public static enum Mission {
        STRIKE,
        FLY;
    }

    public static enum Phase {
        ROUTE,
        ATTACK,
        HOME,
        LOITER;
    }
}
