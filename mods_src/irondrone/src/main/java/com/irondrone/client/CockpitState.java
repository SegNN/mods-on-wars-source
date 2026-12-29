package com.irondrone.client;

import com.google.gson.Gson;
import com.irondrone.IronDrone;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.entity.Su25Entity;
import java.io.Reader;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.GeoModel;

final class CockpitState {
    private static final double NEAR = 48.0;
    private static final double SCAN = 240.0;
    private static final int POWER = 0;
    private static final int SPEED = 1;
    private static final int CLIMB = 2;
    private static final int G = 3;
    private static final int HYDRAULICS = 4;
    private static final int GEAR = 5;
    private static final int THROTTLE = 6;
    private static final int RPM = 7;
    private static final int TEMP = 11;
    private static final int COUNT = 15;
    private static final int WAKE_TICKS = 45;
    private static final int DIE_TICKS = 25;
    private static final int GEAR_TRANSIT = 50;
    private static final float GEAR_UP = -45.0F;
    private static final float GEAR_DOWN = 4.0F;
    private static final float THROTTLE_SWING = 40.0F;
    private static final float PEDAL_SLIDE = 0.7F;
    private static final int GROUND_WIDE = 10;
    private static final int GROUND_DEEP = 9;
    private static final Map<Su24mEntity, CockpitState> FOLLOWED = new WeakHashMap<>();
    private static final Map<String, Optional<CockpitDials.Layout>> LAYOUTS = new HashMap<>();
    private final float[] now = new float[15];
    private final float[] was = new float[15];
    private final CockpitDials.Layout layout;
    private boolean waking;
    private boolean wheels;
    private boolean low;
    private int transit;
    @Nullable
    private final byte[][] ground;
    private int groundAt;

    private CockpitState(Su24mEntity jet, CockpitDials.Layout layout) {
        this.layout = layout;
        boolean map = false;

        for (CockpitDials.Dial d : layout.dials) {
            map |= d.kind.equals("screen") && d.read.equals("map");
        }

        this.ground = map ? new byte[10][9] : null;
        this.wheels = jet.gearDown();

        for (int i = 0; i < 15; i++) {
            this.now[i] = i == 0 ? (manned(jet) ? 1.0F : 0.0F) : target(jet, i);
        }

        System.arraycopy(this.now, 0, this.was, 0, 15);
    }

    static void clear() {
        LAYOUTS.clear();
        FOLLOWED.clear();
    }

    private static Optional<CockpitDials.Layout> layout(String id) {
        return LAYOUTS.computeIfAbsent(
            id, name -> Minecraft.getInstance().getResourceManager().getResource(IronDrone.id("cockpit/" + name + ".json")).map(resource -> {
                try {
                    CockpitDials.Layout var3;
                    try (Reader in = resource.openAsReader()) {
                        var3 = (CockpitDials.Layout)new Gson().fromJson(in, CockpitDials.Layout.class);
                    }

                    return var3;
                } catch (Exception var7) {
                    IronDrone.LOGGER.warn("Could not read the cockpit of {}", name, var7);
                    return null;
                }
            })
        );
    }

    @Nullable
    static CockpitState of(Su24mEntity jet) {
        return FOLLOWED.get(jet);
    }

    CockpitDials.Layout layout() {
        return this.layout;
    }

    static void tick(Su24mEntity jet) {
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        if (jet.position().distanceToSqr(eye) > 2304.0) {
            FOLLOWED.remove(jet);
        } else {
            CockpitState state = FOLLOWED.get(jet);
            if (state == null) {
                Optional<CockpitDials.Layout> layout = layout(jet.airframe().id());
                if (layout.isPresent()) {
                    FOLLOWED.put(jet, new CockpitState(jet, layout.get()));
                }
            } else {
                state.step(jet);
            }
        }
    }

    private static boolean manned(Su24mEntity jet) {
        return !jet.getPassengers().isEmpty() || jet.engineRunning();
    }

    private void step(Su24mEntity jet) {
        System.arraycopy(this.now, 0, this.was, 0, 15);
        boolean on = manned(jet);
        this.waking = on && (this.waking || this.now[0] < 1.0F);
        this.now[0] = Mth.clamp(this.now[0] + (on ? 0.022222223F : -0.04F), 0.0F, 1.0F);
        if (this.now[0] >= 1.0F) {
            this.waking = false;
        }

        for (int i = 1; i < 15; i++) {
            float to = target(jet, i);
            this.now[i] = i == 5
                ? Mth.approach(this.now[i], to, 0.12F)
                : (
                    i >= 11
                        ? this.now[i] + (to - this.now[i]) * 0.04F
                        : (
                            i >= 7
                                ? Mth.approach(this.now[i], to, to > this.now[i] ? 0.016F - 0.001F * (i - 7) : 0.012F + 0.001F * (i - 7))
                                : this.now[i] + (to - this.now[i]) * (i == 6 ? 0.45F : (i == 4 ? 0.08F : 0.25F))
                        )
                );
        }

        if (jet.gearDown() != this.wheels) {
            this.wheels = jet.gearDown();
            this.transit = 50;
        }

        this.transit = Math.max(0, this.transit - 1);
        this.low = jet.flying() && jet.heightOverGround() < 40.0;
        if (this.ground != null && this.now[0] > 0.5F) {
            this.scan(jet);
        }
    }

    private static float target(Su24mEntity jet, int i) {
        Su24mEntity.Airframe frame = jet.airframe();
        if (i >= 7) {
            int engine = i >= 11 ? i - 11 : i - 7;
            boolean running = jet.engineRunning();
            boolean hit = jet.doomed() && engine % 2 == 1;
            float push = Mth.clamp(jet.throttleShown() / Math.max(0.1F, frame.afterburner()), 0.0F, 1.0F);
            if (i >= 11) {
                return hit ? 1.0F : (!running ? 0.0F : 0.22F + 0.45F * push + (jet.afterburner() ? 0.18F : 0.0F) + 0.02F * (engine % 3));
            } else {
                return hit ? 0.05F : (!running ? 0.0F : 0.3F + 0.52F * push + (jet.afterburner() ? 0.1F : 0.0F) + 0.012F * (engine % 3));
            }
        } else {
            return switch (i) {
                case 1 -> (float)(jet.seenSpeed / (frame.vAb() * 1.2));
                case 2 -> Mth.clamp((float)(jet.getY() - jet.yo) * 20.0F / 70.0F, -1.0F, 1.0F);
                case 3 -> (3.0F + jet.stabPull / 20.0F * 7.0F) / 11.0F;
                case 4 -> !manned(jet) ? 0.0F : (jet.doomed() ? 0.08F : 0.3F + 0.5F * jet.integrity());
                case 5 -> jet.gearDown() ? 1.0F : 0.0F;
                case 6 -> jet.throttleShown();
                default -> 0.0F;
            };
        }
    }

    private void scan(Su24mEntity jet) {
        this.groundAt = (this.groundAt + 1) % 10;
        Level level = jet.level();
        float way = (jet.getYRot() + ((this.groundAt + 0.5F) / 10.0F * 2.0F - 1.0F) * 45.0F) * (float) (Math.PI / 180.0);
        int before = Integer.MIN_VALUE;
        MutableBlockPos at = new MutableBlockPos();

        for (int k = 0; k < 9; k++) {
            double far = (k + 0.7) / 9.0 * 240.0;
            int x = Mth.floor(jet.getX() - Mth.sin(way) * far);
            int z = Mth.floor(jet.getZ() + Mth.cos(way) * far);
            byte echo = 0;
            if (level.getChunkSource().hasChunk(x >> 4, z >> 4)) {
                int y = level.getHeight(Types.MOTION_BLOCKING, x, z);
                boolean water = !level.getFluidState(at.set(x, y - 1, z)).isEmpty();
                echo = (byte)(water ? 0 : (before != Integer.MIN_VALUE && y - before >= 3 ? (y - before < 9 ? 2 : 3) : 1));
                before = y;
            }

            this.ground[this.groundAt][k] = echo;
        }
    }

    CockpitDials.Frame frame(Su24mEntity jet, float partialTick) {
        CockpitDials.Frame f = new CockpitDials.Frame();
        long ticks = jet.level().getGameTime();
        f.time = ((float)(ticks % 24000L) + partialTick) / 20.0F;
        f.power = this.at(0, partialTick);
        f.waking = this.waking;
        float shake = !jet.engineRunning() ? 0.0F : (!jet.stalled && !jet.doomed() ? (jet.afterburner() ? 0.007F : 0.003F) : 0.016F);
        f.speed = this.at(1, partialTick) + (jet.seenSpeed > 0.2 ? tremble(f.time, 0) * shake : 0.0F);
        f.climb = this.at(2, partialTick) + tremble(f.time, 1) * shake;
        f.g = this.at(3, partialTick) + tremble(f.time, 2) * shake;
        f.hydraulics = this.at(4, partialTick) + tremble(f.time, 3) * shake;

        for (int i = 0; i < 4; i++) {
            f.rpm[i] = this.at(7 + i, partialTick) + tremble(f.time, 4 + i) * shake;
            f.temp[i] = this.at(11 + i, partialTick) + tremble(f.time, 8 + i) * shake;
        }

        f.sweep = (float)(jet.wingSweep() / Math.toRadians(53.0));
        double zero = jet.level() instanceof ClientLevel seen ? seen.getLevelData().getHorizonHeight(seen) : jet.level().getSeaLevel();
        f.altitude = (float)Math.max(0.0, Mth.lerp(partialTick, jet.yo, jet.getY()) - zero);
        f.pitch = -Mth.lerp(partialTick, jet.xRotO, jet.getXRot());
        f.roll = jet.bank(partialTick);
        float yaw = Mth.rotLerp(partialTick, jet.yRotO, jet.getYRot());
        f.heading = yaw + 180.0F;
        f.hour = ((float)(jet.level().getDayTime() % 24000L) / 1000.0F + 6.0F) % 24.0F;
        f.lamps = this.lamps(jet, f);
        f.blips = JetClient.scope(jet, partialTick);
        f.threats = JetClient.coming(jet);
        BlockPos target = JetClient.aboard() == jet ? JetClient.target(0) : null;
        if (target != null) {
            double dx = target.getX() + 0.5 - jet.getX();
            double dz = target.getZ() + 0.5 - jet.getZ();
            float bearing = (float)(Mth.atan2(-dx, dz) * 180.0F / (float)Math.PI);
            float off = Mth.wrapDegrees(bearing - yaw);
            f.course = bearing + 180.0F;
            double far = Math.hypot(dx, dz);
            if (Math.abs(off) <= 45.0F && far <= 240.0) {
                f.mark = new float[]{off / 45.0F, (float)(far / 240.0)};
            }
        }

        f.ground = this.ground;
        f.groundAt = this.groundAt;
        if (jet instanceof Su25Entity armed) {
            f.stores = new byte[8];
            Su25Entity.Store picked = armed.picked().store;

            for (int i = 0; i < f.stores.length; i++) {
                Su25Entity.Store hung = armed.shown(i);
                f.stores[i] = (byte)(hung == Su25Entity.Store.NONE ? 0 : (hung == picked ? 2 : 1));
            }

            f.rounds = (float)armed.rounds() / Math.max(1, armed.gun().rounds());
        }

        return f;
    }

    private Set<String> lamps(Su24mEntity jet, CockpitDials.Frame f) {
        Set<String> lit = new HashSet<>();
        if (this.transit > 0 ? f.time * 3.0F % 1.0F < 0.5F : this.wheels) {
            lit.add("gear");
        }

        if (jet.doomed() && f.time * 2.5F % 1.0F < 0.6F) {
            lit.add("fire");
        }

        if (!f.threats.isEmpty() && f.time * 5.0F % 1.0F < 0.5F) {
            lit.add("missile");
        }

        if (jet.flying() && (jet.stalled || jet.seenSpeed < jet.airframe().vStall())) {
            lit.add("stall");
        }

        if (jet.afterburner()) {
            lit.add("burner");
        }

        if (this.low) {
            lit.add("low");
        }

        if (!(jet instanceof Su25Entity armed ? armed.ammo(armed.picked()) <= 0 : jet.missiles() <= 0)) {
            lit.add("ready");
        }

        for (int i = 0; i < 4; i++) {
            if (this.now[7 + i] > 0.25F) {
                lit.add("run" + (i + 1));
            }
        }

        return lit;
    }

    private float at(int i, float partialTick) {
        return Mth.lerp(partialTick, this.was[i], this.now[i]);
    }

    private static float tremble(float time, int which) {
        return Mth.sin(time * (31.0F + which * 3.7F) + which * 2) * 0.6F + Mth.sin(time * (47.0F - which * 2.3F) + which) * 0.4F;
    }

    static void pose(GeoModel<Su24mEntity> model, Su24mEntity jet, float partialTick) {
        CockpitState state = FOLLOWED.get(jet);
        if (state != null) {
            float pull = Mth.lerp(partialTick, jet.stabPullO, jet.stabPull) / 20.0F;
            float roll = Mth.lerp(partialTick, jet.stabRollO, jet.stabRoll) / 15.0F;
            float foot = Mth.lerp(partialTick, jet.rudderO, jet.rudder) / 20.0F;
            float[] stick = state.layout.stick;
            float back = pull * stick[0] * (float) (Math.PI / 180.0);
            float side = -roll * stick[1] * (float) (Math.PI / 180.0);
            float wheel = -roll * state.layout.yoke * (float) (Math.PI / 180.0);

            for (String seat : new String[]{"", "2"}) {
                model.getBone("ck_stick" + seat).ifPresent(b -> {
                    b.setRotX(back);
                    b.setRotZ(side);
                });
                model.getBone("ck_yoke" + seat).ifPresent(b -> b.setRotZ(wheel));
                model.getBone("ck_pedal_l" + seat).ifPresent(b -> b.setPosZ(foot * 0.7F));
                model.getBone("ck_pedal_r" + seat).ifPresent(b -> b.setPosZ(-foot * 0.7F));
            }

            float lever = (0.5F - state.at(6, partialTick)) * 40.0F * (float) (Math.PI / 180.0);

            for (int i = 1; i <= 4; i++) {
                model.getBone("ck_throttle_" + i).ifPresent(b -> b.setRotX(lever));
            }

            float gear = Mth.lerp(state.at(5, partialTick), -45.0F, 4.0F) * (float) (Math.PI / 180.0);
            model.getBone("ck_gear").ifPresent(b -> b.setRotX(gear));
        }
    }
}
