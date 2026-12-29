package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import com.irondrone.entity.Banked;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.HimarsRocketEntity;
import com.irondrone.entity.StrelaMissileEntity;
import com.irondrone.entity.Su24mEntity;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public final class SmokeTrails {
    private static final double FLAME_LENGTH = 3.6;
    private static final double FLAME_WIDTH = 0.4;
    private static final double FLAME_AHEAD = 0.35;
    private static final double FAR_GROW = 2.0;
    private static final double WRECK_FIRE = 1.6;
    private static final float[][] PLUME_GLOW = new float[][]{
        {1.45F, 2.5F, 0.16F, 255.0F, 112.0F, 40.0F, 0.32F},
        {1.15F, 1.7F, 0.1F, 255.0F, 178.0F, 76.0F, 0.55F},
        {0.6F, 1.05F, 0.08F, 255.0F, 230.0F, 156.0F, 0.65F}
    };
    private static final float[] KNOTS = new float[]{0.16F, 0.3F, 0.43F, 0.55F};
    private static final int BODY_PIECES = 14;
    private static final double FLAME_SEEN = 1500.0;
    private static final int LIFE = 320;
    private static final double WIDTH = 0.12;
    private static final double SPREAD = 0.55;
    private static final double STEP = 0.14;
    private static final double FADE_FROM = 0.3;
    private static final float SHADE = 0.95F;
    private static final double LEAST_STEP = 0.08;
    private static final int MOST_PUFFS = 30000;
    private static final double SPARSER_FROM = 64.0;
    private static final double RISE = 0.006;
    private static final double DRIFT = 10.0;
    private static final double EDDY = 0.008;
    private static final double SOFT_END = 2.5;
    private static final double LIT_REACH = 10.0;
    private static final double GLOW_SEEN = 1200.0;
    private static final double STAR_SEEN = 3200.0;
    private static final double SKY_WARM = 0.4;
    private static final double SKY_CLOSE = 2.0;
    private static final double CLOSE_FULL = 150.0;
    private static final double CLOSE_NONE = 500.0;
    private static final double SPOT_SEEN = 0.0075;
    private static final double SPOT_LEAST = 0.2;
    private static final double[] SPOT_RADII = new double[]{1.0, 1.0, 2.3, 5.0, 11.0};
    private static final int[][] SPOT_COLOURS = new int[][]{{255, 250, 235}, {255, 250, 235}, {255, 215, 160}, {255, 170, 110}, {255, 150, 100}};
    private static final int[][] SPOT_WARM = new int[][]{{255, 214, 150}, {255, 214, 150}, {255, 175, 100}, {255, 140, 80}, {255, 120, 70}};
    private static final float[] SPOT_A = new float[]{1.0F, 0.8F, 0.7F, 0.35F, 0.12F};
    private static final float FLARE_SHIMMER = 1.5F;
    private static final float FLARE_SHIMMER_DEPTH = 0.2F;
    private static final float FLARE_DIP = 3.0F;
    private static final float FLARE_DIP_DEPTH = 0.55F;
    private static final float FLARE_DIP_FROM = 0.55F;
    private static final float FLARE_DIP_FULL = 0.95F;
    private static final float SPOT_DAY = 0.3F;
    private static final double GLARE_LOOK = 384.0;
    private static final float GLARE_FADE = 3.0F;
    private static final float SUSTAIN = 0.7F;
    private static final int SUSTAIN_SHARE = 2;
    private static final int SUSTAIN_LEAST = 60;
    private static final int SUSTAIN_MOST = 300;
    private static final int SUSTAIN_FADE = 30;
    private static final double LEAST_WIDTH = 0.0022;
    private static final double PIECE = 1.5;
    private static final int MAX_PIECES = 16;
    private static final double ROPE_HELD = 0.15;
    private static final double ROPE = 0.08;
    private static final int MOST_LAID = 24;
    private static final double SWELL = 0.14;
    private static final double SWELL_EVERY = 16.0;
    private static final double LAUNCH_SWELL = 0.7;
    private static final double LAUNCH_TICKS = 30.0;
    private static final double CLEARS = 0.2;
    private static final double CLEAR_WAY = 40.0;
    private static final List<SmokeTrails.Trail> trails = new ArrayList<>();
    private static int clock;
    private static final double TORCH_LENGTH = 2.0;
    private static final double TORCH_WIDTH = 0.16;
    private static final double TORCH_STAR_FROM = 40.0;
    private static final double TORCH_STAR_FULL = 160.0;
    private static final int TORCH_PIECES = 12;
    private static final int CORE_PIECES = 6;
    private static final float[] TORCH_STOPS = new float[]{0.0F, 0.3F, 0.62F, 1.0F};
    private static final int[][] TORCH_COLOURS = new int[][]{{255, 238, 176}, {255, 196, 84}, {250, 128, 44}, {210, 64, 28}};
    private static final double[] NEW_X = new double[4];
    private static final double[] NEW_Y = new double[4];
    private static final double[] NEW_Z = new double[4];
    private static final double[] NEW_ALONG = new double[4];
    private static final double[] NEW_AGE = new double[4];
    private static final double[] NEW_DENSE = new double[4];
    private static int puffsLeft;
    private static final float[] LIT = new float[3];
    private static final double STRETCHED = 4.0;

    private SmokeTrails() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == Stage.AFTER_PARTICLES) {
                render(event.getCamera(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
            }
        });
        WorldLeft.then(trails::clear);
        Smokes.add(SmokeTrails::smoke);
    }

    public static void feed(Entity source, double lift, double back, double size, double flame) {
        feed(source, lift, back, size, flame, 1.0);
    }

    public static void feed(Entity source, double lift, double back, double size, double flame, double thick) {
        feed(source, SmokeTrails.Style.MISSILE, 0, lift, back, 0.0, size, flame, thick);
    }

    public static void feed(Entity source, double lift, double back, double size, double flame, double thick, double dense) {
        feed(source, SmokeTrails.Style.MISSILE, 0, lift, back, 0.0, size, flame, thick, dense);
    }

    public static void feed(Entity source, SmokeTrails.Style style, int nozzle, double lift, double back, double side, double size, double flame, double thick) {
        feed(source, style, nozzle, lift, back, side, size, flame, thick, 1.0);
    }

    public static void feed(
        Entity source, SmokeTrails.Style style, int nozzle, double lift, double back, double side, double size, double flame, double thick, double dense
    ) {
        SmokeTrails.Trail trail = null;
        SmokeTrails.Trail before = null;

        for (SmokeTrails.Trail t : trails) {
            if (t.source == source && t.style == style && t.nozzle == nozzle) {
                if (t.fed >= clock - 1) {
                    trail = t;
                    break;
                }

                before = t;
            }
        }

        if (trail == null) {
            trail = new SmokeTrails.Trail(source, style, nozzle, lift, back, side, size, thick);
            trails.add(trail);
            if (before != null) {
                trail.burned = before.burned;
                before.burned = 0;
                before.outFor = -1;
            }
        }

        trail.flame = flame;
        trail.dense = Mth.clamp(dense, 0.0, 1.0);
        if (style == SmokeTrails.Style.JET) {
            trail.fed = clock;
        } else {
            Vec3 at = trail.nozzle(1.0F);
            double along = 0.0;
            if (!trail.nodes.isEmpty()) {
                SmokeTrails.Node last = trail.nodes.get(trail.nodes.size() - 1);
                along = last.along + Math.sqrt(at.distanceToSqr(last.x, last.y, last.z));
            }

            trail.nodes.add(new SmokeTrails.Node(at, along, clock, trail.dense));
            trail.fed = clock;
            if (style == SmokeTrails.Style.MISSILE && ClientConfig.ownBlasts()) {
                lay(trail, at, along);
            }
        }
    }

    private static void lay(SmokeTrails.Trail t, Vec3 at, double along) {
        double launch = t.launchedAt == Integer.MIN_VALUE ? 0.0 : Math.max(0.0, 1.0 - (clock - t.launchedAt) / 30.0);
        double thick = t.thick * (1.0 + 0.7 * launch);
        double spacing = PixelBlasts.trailSpacing(thick, ClientSounds.listener().distanceTo(at)) / Math.max(0.25, t.dense);
        Vec3 motion = t.source.getDeltaMovement();
        if (!(t.laidAt < 0.0) && t.nodes.size() >= 2) {
            SmokeTrails.Node last = t.nodes.get(t.nodes.size() - 2);
            double from = last.along;
            double length = along - from;
            spacing = Math.max(spacing, length / 24.0);
            if (along - t.laidAt > Math.max(64.0, spacing * 24.0 * 2.0)) {
                t.laidAt = along - spacing * 24.0;
            }

            while (t.laidAt + spacing <= along) {
                t.laidAt += spacing;
                double f = length > 1.0E-6 ? Mth.clamp((t.laidAt - from) / length, 0.0, 1.0) : 1.0;
                PixelBlasts.trailPuff(
                    new Vec3(Mth.lerp(f, last.x, at.x), Mth.lerp(f, last.y, at.y), Mth.lerp(f, last.z, at.z)),
                    thick,
                    t.dense,
                    motion,
                    (float)f,
                    stay(t, t.laidAt)
                );
            }
        } else {
            PixelBlasts.trailPuff(at, thick, t.dense, motion, 0.0F, stay(t, along));
            t.laidAt = along;
        }
    }

    private static double stay(SmokeTrails.Trail t, double along) {
        return t.offTruck ? 0.2 + 0.8 * smooth(0.0, 40.0, along) : 1.0;
    }

    public static void handOver(Entity from, Entity to) {
        for (SmokeTrails.Trail t : trails) {
            if (t.source == from) {
                t.source = to;
            }
        }
    }

    private static boolean samMotor(SmokeTrails.Trail t) {
        return t.style == SmokeTrails.Style.MISSILE && t.flame > 0.0 && t.live() && t.source instanceof StrelaMissileEntity;
    }

    private static boolean samTrail(SmokeTrails.Trail t) {
        return t.style == SmokeTrails.Style.MISSILE && t.source instanceof StrelaMissileEntity;
    }

    private static float motorLight(SmokeTrails.Trail t) {
        if (samMotor(t)) {
            return (float)Math.max(0.7F, Math.min(1.0, t.flame));
        } else if (t.outFor >= 0 && samTrail(t) && !t.source.isRemoved()) {
            int lasts = Mth.clamp(t.burned * 2, 60, 300);
            return 0.7F * (1.0F - (float)smooth(lasts - 30, lasts, t.outFor));
        } else {
            return 0.0F;
        }
    }

    static boolean motorsBurning() {
        for (SmokeTrails.Trail t : trails) {
            if (motorLight(t) > 0.0F) {
                return true;
            }
        }

        return false;
    }

    static void motors(float partialTick, SmokeTrails.MotorSink sink) {
        for (SmokeTrails.Trail t : trails) {
            float light = motorLight(t);
            if (light > 0.0F) {
                sink.motor(motorAt(t, partialTick), t.size, light * (0.5F + 0.5F * flare(t, partialTick)), (float)t.phase[5]);
            }
        }
    }

    private static Vec3 motorAt(SmokeTrails.Trail t, float partialTick) {
        return t.nozzle(partialTick).subtract(t.axis(partialTick).scale(3.6 * t.size * Math.min(1.0, t.flame) * 0.12));
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            trails.clear();
        } else if (!mc.isPaused()) {
            clock++;
            Iterator<SmokeTrails.Trail> it = trails.iterator();

            while (it.hasNext()) {
                SmokeTrails.Trail t = it.next();
                if (samMotor(t)) {
                    t.burned++;
                    t.outFor = -1;
                } else if (t.burned > 0 && samTrail(t)) {
                    t.outFor = t.outFor < 0 ? 0 : t.outFor + 1;
                }

                float light = motorLight(t);
                if (light > 0.0F) {
                    boolean open = open(mc, motorAt(t, 1.0F));
                    t.glare = Mth.clamp(t.glare + (open ? 1 : -1) / 3.0F, 0.0F, 1.0F);
                    Vec3 at = motorAt(t, 1.0F);
                    double close = closeBy(at.distanceTo(ClientSounds.listener()));
                    SkyGlow.burn(at, (float)(0.4 * (1.0 + 2.0 * close) * t.size * light));
                }

                while (!t.nodes.isEmpty() && clock - t.nodes.get(0).born > t.style.life) {
                    t.nodes.remove(0);
                }

                if (t.nodes.isEmpty() && !t.live() && light <= 0.0F) {
                    it.remove();
                } else {
                    for (SmokeTrails.Node n : t.nodes) {
                        double age = (double)(clock - n.born) / t.style.life;
                        double taken = Math.min(1.0, age * 6.0);
                        n.x = n.x + (Wind.x * 10.0 + t.sway(n.along, 0) * 0.008) * taken;
                        n.y = n.y + (0.006 * (1.0 - age) + t.sway(n.along, 1) * 0.008 * 0.6 * taken);
                        n.z = n.z + (Wind.z * 10.0 + t.sway(n.along, 2) * 0.008) * taken;
                    }
                }
            }
        }
    }

    private static void render(Camera camera, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != null && !trails.isEmpty()) {
            BufferSource buffers = mc.renderBuffers().bufferSource();
            Matrix4f m = Glows.view(camera);
            if (Glows.ready()) {
                if (Glows.flatReady()) {
                    VertexConsumer vc = AfterShaders.buffer(buffers, Glows.FLAT);
                    torchBodies(vc, m, camera, partialTick);
                    AfterShaders.endBatch(buffers, Glows.FLAT);
                }

                VertexConsumer vc = AfterShaders.buffer(buffers, Glows.WORLD);
                glows(vc, m, camera, partialTick);
                AfterShaders.endBatch(buffers, Glows.WORLD);
                vc = AfterShaders.buffer(buffers, Glows.SOFT);
                flames(vc, m, camera, partialTick);
                AfterShaders.endBatch(buffers, Glows.SOFT);
                vc = AfterShaders.buffer(buffers, Glows.OVERLAY);
                spots(vc, m, camera, partialTick);
                AfterShaders.endBatch(buffers, Glows.OVERLAY);
            }

            if (Fires.ready()) {
                VertexConsumer vc = AfterShaders.buffer(buffers, Fires.WORLD);
                wreckFires(vc, m, camera, partialTick);
                AfterShaders.endBatch(buffers, Fires.WORLD);
            }
        }
    }

    private static void glows(VertexConsumer vc, Matrix4f m, Camera camera, float partialTick) {
        Vec3 cam = camera.getPosition();
        Vec3 left = new Vec3(camera.getLeftVector());
        Vec3 up = new Vec3(camera.getUpVector());
        float night = SkyGlow.night(partialTick);
        float time = clock + partialTick;
        double drawn = Minecraft.getInstance().gameRenderer.getDepthFar() * 0.6;

        for (SmokeTrails.Trail t : trails) {
            if (t.live() && !(t.flame <= 0.0) && !(t.source instanceof HimarsRocketEntity)) {
                boolean missile = t.style == SmokeTrails.Style.MISSILE;
                Vec3 c = t.nozzle(partialTick).subtract(t.axis(partialTick).scale(3.6 * t.size * Math.min(1.0, t.flame) * 0.12)).subtract(cam);
                double d = c.length();
                if (!(d > (missile ? 3200.0 : 1200.0))) {
                    double k = d > drawn ? drawn / d : 1.0;
                    c = c.scale(k);
                    float waver = 0.93F + 0.045F * Mth.sin(time * 0.8F + (float)t.phase[0]) + 0.025F * Mth.sin(time * 2.1F + (float)t.phase[1]);
                    float seen = torchy(t) ? (float)smooth(40.0, 160.0, d) : 1.0F;
                    if (!(seen <= 0.01F)) {
                        float f = (float)Math.min(1.0, t.flame) * waver * seen;
                        float dusk = 0.4F + 0.6F * night;
                        double s = t.size;
                        double lit = 0.65 + 0.35 * night;
                        double burning = 0.5 + 0.5 * f;
                        double halo = Math.max(1.8 * s, d * 0.0095) * lit * burning * k;
                        double wide = Math.max(4.7 * s, d * 0.015) * lit * burning * k;
                        float faint = 1.0F - 0.6F * (float)smooth(150.0, 900.0, d);
                        boolean sam = missile && t.source instanceof StrelaMissileEntity;
                        float hazed = sam && BlastLight.working() ? 1.0F - 0.7F * night : 1.0F;
                        if (!sam) {
                            Glows.oval(vc, m, c, left.scale(wide), up.scale(wide), 255, 104, 36, 0.09F * f * dusk * faint * hazed);
                            Glows.oval(vc, m, c, left.scale(halo), up.scale(halo), 255, 168, 78, 0.3F * f * dusk * faint * hazed);
                        }

                        if (missile && !sam) {
                            double ring = Math.max(0.6 * s, d * (0.0045 + 0.0025 * night)) * burning * k;
                            double core = Math.max(0.26 * s, d * 0.0032) * burning * k;
                            Glows.oval(vc, m, c, left.scale(ring), up.scale(ring), 255, 206, 128, 0.55F * f * (0.45F + 0.55F * night));
                            Glows.oval(vc, m, c, left.scale(core), up.scale(core), 255, 250, 236, Math.min(1.0F, 1.05F * f));
                            if (d > 120.0 && night > 0.05F) {
                                Glows.oval(vc, m, c, left.scale(core * 6.0), up.scale(core * 0.32), 255, 232, 196, 0.32F * f * night);
                            }
                        }
                    }
                }
            }
        }
    }

    private static void flames(VertexConsumer vc, Matrix4f m, Camera camera, float partialTick) {
        Vec3 cam = camera.getPosition();
        Vec3 left = new Vec3(camera.getLeftVector());
        Vec3 up = new Vec3(camera.getUpVector());
        float time = clock + partialTick;
        float night = SkyGlow.night(partialTick);

        for (SmokeTrails.Trail t : trails) {
            if (t.live() && !(t.flame <= 0.0) && t.style == SmokeTrails.Style.MISSILE) {
                if (torchy(t)) {
                    SmokeTrails.Torch torch = torch(t, cam, partialTick);
                    if (torch != null) {
                        torchLight(vc, m, torch, cam, left, up, night);
                    }
                } else {
                    Vec3 dir = t.axis(partialTick);
                    Vec3 at = t.nozzle(partialTick);
                    float flicker = 0.96F + 0.025F * Mth.sin(time * 1.1F + (float)t.phase[2]) + 0.015F * Mth.sin(time * 2.7F + (float)t.phase[3]);
                    double burn = Math.min(1.0, t.flame);
                    double length = 3.6 * t.size * (0.35 + 0.65 * burn) * flicker;
                    double width = 0.4 * t.size * (0.6 + 0.4 * burn);
                    Vec3 mid = at.subtract(dir.scale(length * 0.5));
                    Vec3 toEye = cam.subtract(mid);
                    double d = toEye.length();
                    if (!(d > 1500.0)) {
                        boolean rocket = t.source instanceof HimarsRocketEntity;
                        double grow = Math.max(1.0, d * 0.004 / width);
                        if (!rocket) {
                            grow = Math.min(grow, 2.0);
                        }

                        length *= grow;
                        width *= grow;
                        float bright = (float)(burn * flicker * (rocket ? 1.0 : 1.0 - smooth(600.0, 1500.0, d)));
                        if (!(bright <= 0.01F)) {
                            double endOn = d < 0.001 ? 1.0 : Math.abs(dir.dot(toEye.scale(1.0 / d)));
                            Vec3 side = dir.cross(toEye);
                            if (side.lengthSqr() > 1.0E-10 && endOn < 0.995) {
                                side = side.normalize();

                                for (float[] layer : PLUME_GLOW) {
                                    double len = length * layer[0];
                                    double w = width * layer[1];
                                    double ahead = Math.min(len * layer[2], 0.35);
                                    Vec3 c = at.subtract(dir.scale(len * 0.5 - ahead)).subtract(cam);
                                    Glows.oval(vc, m, c, side.scale(w), dir.scale(-len * 0.5), (int)layer[3], (int)layer[4], (int)layer[5], layer[6] * bright);
                                }

                                for (int i = 0; i < 14; i++) {
                                    double y0 = i / 14.0;
                                    double y1 = (i + 1) / 14.0;
                                    Vec3 c0 = at.subtract(dir.scale(length * y0)).subtract(cam);
                                    Vec3 c1 = at.subtract(dir.scale(length * y1)).subtract(cam);
                                    Vec3 s0 = side.scale(width * spindle(y0));
                                    Vec3 s1 = side.scale(width * spindle(y1));
                                    int a0 = Math.round(255.0F * bright * heat(y0));
                                    int a1 = Math.round(255.0F * bright * heat(y1));
                                    int g0 = mix(250, 150, y0);
                                    int g1 = mix(250, 150, y1);
                                    int b0 = mix(232, 60, y0);
                                    int b1 = mix(232, 60, y1);
                                    int eg0 = mix(196, 92, y0);
                                    int eg1 = mix(196, 92, y1);
                                    int eb0 = mix(96, 30, y0);
                                    int eb1 = mix(96, 30, y1);

                                    for (int k = -1; k <= 1; k += 2) {
                                        Vec3 e0 = c0.add(s0.scale(k));
                                        Vec3 e1 = c1.add(s1.scale(k));
                                        Glows.plain(vc, m, c0, 255, g0, b0, a0);
                                        Glows.plain(vc, m, e0, 255, eg0, eb0, 0);
                                        Glows.plain(vc, m, e1, 255, eg1, eb1, 0);
                                        Glows.plain(vc, m, c0, 255, g0, b0, a0);
                                        Glows.plain(vc, m, e1, 255, eg1, eb1, 0);
                                        Glows.plain(vc, m, c1, 255, g1, b1, a1);
                                    }
                                }

                                if (d < 750.0 && !(t.source instanceof HimarsRocketEntity)) {
                                    for (int i = 0; i < KNOTS.length; i++) {
                                        float y = KNOTS[i];
                                        float shimmer = 0.85F + 0.15F * Mth.sin(time * 2.2F + i * 1.9F + (float)t.phase[4]);
                                        float a = bright * shimmer * (0.62F - 0.85F * y);
                                        if (!(a <= 0.02F)) {
                                            Vec3 c = at.subtract(dir.scale(length * y)).subtract(cam);
                                            double w = width * spindle(y) * 0.62;
                                            Glows.oval(vc, m, c, side.scale(w), dir.scale(width * 0.55), 255, 246, 214, a);
                                        }
                                    }
                                }
                            }

                            float round = (float)smooth(0.45, 0.95, endOn);
                            if (round > 0.0F) {
                                Vec3 c = at.subtract(dir.scale(width * 0.5)).subtract(cam);
                                double r = width * 0.75;
                                Glows.oval(vc, m, c, left.scale(r), up.scale(r), 255, 214, 130, round * bright * 0.8F);
                                Glows.oval(vc, m, c, left.scale(r * 0.5), up.scale(r * 0.5), 255, 250, 232, round * bright);
                            }
                        }
                    }
                }
            }
        }
    }

    private static boolean torchy(SmokeTrails.Trail t) {
        return t.style == SmokeTrails.Style.MISSILE && t.source instanceof StrelaMissileEntity missile && missile.torchFlame();
    }

    @Nullable
    private static SmokeTrails.Torch torch(SmokeTrails.Trail t, Vec3 cam, float partialTick) {
        if (t.live() && !(t.flame <= 0.0) && torchy(t)) {
            float time = clock + partialTick;
            Vec3 dir = t.axis(partialTick);
            Vec3 at = t.nozzle(partialTick);
            float flicker = 0.96F + 0.025F * Mth.sin(time * 1.1F + (float)t.phase[2]) + 0.015F * Mth.sin(time * 2.7F + (float)t.phase[3]);
            double burn = Math.min(1.0, t.flame);
            double length = 2.0 * t.size * (0.35 + 0.65 * burn) * flicker;
            double width = 0.16 * t.size * (0.6 + 0.4 * burn);
            Vec3 toEye = cam.subtract(at.subtract(dir.scale(length * 0.5)));
            double d = toEye.length();
            if (d > 1500.0) {
                return null;
            } else {
                double grow = Mth.clamp(d * 0.004 / width, 1.0, 2.0);
                float bright = (float)(burn * (1.0 - smooth(600.0, 1500.0, d)));
                if (bright <= 0.01F) {
                    return null;
                } else {
                    double endOn = d < 0.001 ? 1.0 : Math.abs(dir.dot(toEye.scale(1.0 / d)));
                    Vec3 side = dir.cross(toEye);
                    side = side.lengthSqr() > 1.0E-10 ? side.normalize() : Vec3.ZERO;
                    return new SmokeTrails.Torch(at, dir, side, length * grow, width * grow, bright, endOn);
                }
            }
        } else {
            return null;
        }
    }

    private static void torchBodies(VertexConsumer vc, Matrix4f m, Camera camera, float partialTick) {
        Vec3 cam = camera.getPosition();

        for (SmokeTrails.Trail t : trails) {
            SmokeTrails.Torch f = torch(t, cam, partialTick);
            if (f != null && f.side() != Vec3.ZERO && !(f.endOn() >= 0.995)) {
                for (int i = 0; i < 12; i++) {
                    double y0 = i / 12.0;
                    double y1 = (i + 1) / 12.0;
                    Vec3 c0 = f.at().subtract(f.dir().scale(f.length() * y0)).subtract(cam);
                    Vec3 c1 = f.at().subtract(f.dir().scale(f.length() * y1)).subtract(cam);
                    double w0 = f.width() * torchSpan(y0);
                    double w1 = f.width() * torchSpan(y1);
                    int a0 = Math.round(234.6F * f.bright() * (1.0F - (float)smooth(0.62, 1.0, y0)));
                    int a1 = Math.round(234.6F * f.bright() * (1.0F - (float)smooth(0.62, 1.0, y1)));
                    int[] k0 = torchColour(y0);
                    int[] k1 = torchColour(y1);

                    for (int s = -1; s <= 1; s += 2) {
                        Vec3 m0 = c0.add(f.side().scale(w0 * 0.5 * s));
                        Vec3 m1 = c1.add(f.side().scale(w1 * 0.5 * s));
                        Vec3 e0 = c0.add(f.side().scale(w0 * s));
                        Vec3 e1 = c1.add(f.side().scale(w1 * s));
                        Glows.flat(vc, m, c0, k0[0], k0[1], k0[2], a0);
                        Glows.flat(vc, m, m0, k0[0], k0[1], k0[2], a0);
                        Glows.flat(vc, m, m1, k1[0], k1[1], k1[2], a1);
                        Glows.flat(vc, m, c0, k0[0], k0[1], k0[2], a0);
                        Glows.flat(vc, m, m1, k1[0], k1[1], k1[2], a1);
                        Glows.flat(vc, m, c1, k1[0], k1[1], k1[2], a1);
                        Glows.flat(vc, m, m0, k0[0], k0[1], k0[2], a0);
                        Glows.flat(vc, m, e0, k0[0], k0[1], k0[2], 0);
                        Glows.flat(vc, m, e1, k1[0], k1[1], k1[2], 0);
                        Glows.flat(vc, m, m0, k0[0], k0[1], k0[2], a0);
                        Glows.flat(vc, m, e1, k1[0], k1[1], k1[2], 0);
                        Glows.flat(vc, m, m1, k1[0], k1[1], k1[2], a1);
                    }
                }
            }
        }
    }

    private static void torchLight(VertexConsumer vc, Matrix4f m, SmokeTrails.Torch f, Vec3 cam, Vec3 left, Vec3 up, float night) {
        double length = f.length();
        double width = f.width();
        float b = f.bright();
        if (f.side() != Vec3.ZERO && f.endOn() < 0.995) {
            Vec3 g = f.at().subtract(f.dir().scale(length * 0.3)).subtract(cam);
            Glows.oval(
                vc, m, g, f.side().scale(width * (3.75 + 2.1 * night)), f.dir().scale(length * (0.47 + 0.13 * night)), 255, 150, 70, (0.1F + 0.3F * night) * b
            );
            torchCore(vc, m, f, cam, 0.36, 0.44, 0.8F * b);
            torchCore(vc, m, f, cam, 0.3, 0.22, 0.8F * b);
            Glows.oval(
                vc,
                m,
                f.at().subtract(f.dir().scale(length * 0.167)).subtract(cam),
                f.side().scale(width * 0.46),
                f.dir().scale(length * 0.03),
                255,
                250,
                230,
                0.9F * b
            );
        }

        double r = width * 1.75;
        Glows.oval(vc, m, f.at().subtract(f.dir().scale(length * 0.017)).subtract(cam), left.scale(r), up.scale(r), 255, 236, 196, (0.35F + 0.35F * night) * b);
        float round = (float)smooth(0.45, 0.95, f.endOn());
        if (round > 0.0F) {
            Vec3 c = f.at().subtract(f.dir().scale(width * 0.5)).subtract(cam);
            double o = width * 1.9;
            Glows.oval(vc, m, c, left.scale(o), up.scale(o), 255, 196, 100, round * b * 0.8F);
            Glows.oval(vc, m, c, left.scale(o * 0.5), up.scale(o * 0.5), 255, 250, 232, round * b);
        }
    }

    private static void torchCore(VertexConsumer vc, Matrix4f m, SmokeTrails.Torch f, Vec3 cam, double share, double span, float a) {
        double length = f.length() * share;

        for (int i = 0; i < 6; i++) {
            double y0 = i / 6.0;
            double y1 = (i + 1) / 6.0;
            Vec3 c0 = f.at().subtract(f.dir().scale(length * y0)).subtract(cam);
            Vec3 c1 = f.at().subtract(f.dir().scale(length * y1)).subtract(cam);
            double w0 = f.width() * span * Math.pow(1.0 - y0, 0.6);
            double w1 = f.width() * span * Math.pow(1.0 - y1, 0.6);
            int a0 = Math.round(255.0F * a * (float)(1.0 - y0 * y0));
            int a1 = Math.round(255.0F * a * (float)(1.0 - y1 * y1));

            for (int s = -1; s <= 1; s += 2) {
                Vec3 e0 = c0.add(f.side().scale(w0 * s));
                Vec3 e1 = c1.add(f.side().scale(w1 * s));
                Glows.plain(vc, m, c0, 255, 252, 236, a0);
                Glows.plain(vc, m, e0, 255, 252, 236, 0);
                Glows.plain(vc, m, e1, 255, 252, 236, 0);
                Glows.plain(vc, m, c0, 255, 252, 236, a0);
                Glows.plain(vc, m, e1, 255, 252, 236, 0);
                Glows.plain(vc, m, c1, 255, 252, 236, a1);
            }
        }
    }

    private static double torchSpan(double y) {
        return (0.62 + 0.38 * smooth(0.0, 0.16, y)) * Math.pow(Math.max(0.0, 1.0 - y), 0.75);
    }

    private static int[] torchColour(double y) {
        for (int i = 1; i < TORCH_STOPS.length; i++) {
            if (y <= TORCH_STOPS[i]) {
                double k = (y - TORCH_STOPS[i - 1]) / (TORCH_STOPS[i] - TORCH_STOPS[i - 1]);
                int[] a = TORCH_COLOURS[i - 1];
                int[] b = TORCH_COLOURS[i];
                return new int[]{mix(a[0], b[0], k), mix(a[1], b[1], k), mix(a[2], b[2], k)};
            }
        }

        return TORCH_COLOURS[TORCH_COLOURS.length - 1];
    }

    private static void wreckFires(VertexConsumer vc, Matrix4f m, Camera camera, float partialTick) {
        Vec3 cam = camera.getPosition();
        Vec3 left = new Vec3(camera.getLeftVector());
        Vec3 up = new Vec3(camera.getUpVector());
        float time = clock + partialTick;

        for (SmokeTrails.Trail t : trails) {
            if (t.live() && !(t.flame <= 0.0) && t.style == SmokeTrails.Style.WRECK) {
                Vec3 dir = t.axis(partialTick);
                Vec3 at = t.nozzle(partialTick);
                double length = 1.6 * t.size * t.flame * (0.9 + 0.1 * Math.sin(clock * 2.3 + t.phase[0] * 5.0));
                Vec3 tip = at.subtract(dir.scale(length));
                Vec3 toEye = cam.subtract(at.add(tip).scale(0.5));
                double d = toEye.length();
                if (!(d > 1500.0)) {
                    float bright = (float)Math.min(1.0, t.flame);
                    float burnt = 0.08F + 0.35F * (1.0F - bright);
                    Vec3 side = dir.cross(toEye);
                    if (side.lengthSqr() > 1.0E-10) {
                        side = side.normalize().scale(Math.max(0.36800000000000005 * t.size, d * 0.004));
                        Vec3 half = tip.subtract(at).scale(0.5);
                        Fires.quad(vc, m, at.add(half).subtract(cam), side, half, time + t.flameSeed * 60.0F, t.flameSeed, true, burnt, bright);
                    }

                    double endOn = toEye.lengthSqr() < 1.0E-6 ? 1.0 : Math.abs(dir.dot(toEye.normalize()));
                    double g = Math.max(0.16000000000000003 * t.size * Math.max(0.5, t.flame) * (1.5 + 1.2 * smooth(0.5, 0.95, endOn)), d * 0.004);
                    Vec3 c = at.subtract(dir.scale(length * 0.12)).subtract(cam);
                    Fires.quad(
                        vc,
                        m,
                        c,
                        left.scale(g),
                        up.scale(g),
                        time + t.flameSeed * 60.0F,
                        t.flameSeed,
                        false,
                        burnt * 0.5F,
                        bright * (0.55F + 0.45F * (float)smooth(0.4, 0.95, endOn))
                    );
                }
            }
        }
    }

    private static double spindle(double y) {
        return (0.5 + 0.5 * smooth(0.0, 0.2, y)) * Math.pow(1.0 - y, 0.7);
    }

    private static int mix(int from, int to, double y) {
        return (int)Math.round(from + (to - from) * Mth.clamp(y, 0.0, 1.0));
    }

    private static float heat(double y) {
        return (float)Mth.clamp(1.2 * Math.pow(1.0 - y, 0.9), 0.0, 1.0);
    }

    private static boolean farOff(SmokeTrails.Trail t, Vec3 cam, float partialTick) {
        if (!farKind(t)) {
            return false;
        } else {
            Vec3 end = t.live()
                ? t.nozzle(partialTick)
                : new Vec3(t.nodes.get(t.nodes.size() - 1).x, t.nodes.get(t.nodes.size() - 1).y, t.nodes.get(t.nodes.size() - 1).z);
            return FarDrones.beyondFog(end.distanceTo(cam));
        }
    }

    private static boolean farKind(SmokeTrails.Trail t) {
        return !(t.source instanceof GuidedMunition);
    }

    private static int lightAt(ClientLevel level, BlockPos pos) {
        return level.hasChunkAt(pos) ? LevelRenderer.getLightColor(level, pos) : LightTexture.pack(0, 15);
    }

    private static void curve(SmokeTrails.Trail t, ClientLevel level, float partialTick) {
        List<SmokeTrails.Node> nodes = t.nodes;
        int count = nodes.size();
        if (count < 2) {
            t.points = 0;
        } else {
            double life = t.style.life;
            boolean live = t.live();
            int fixed = live ? Math.max(0, count - 3) : count - 1;
            if (t.keptAt != clock || t.keptNodes != count || t.keptLive != live) {
                t.keptLive = live;
                t.room((count - 1) * 16 + 1);
                int n = 0;

                for (int i = 0; i < fixed; i++) {
                    SmokeTrails.Node p0 = nodes.get(Math.max(0, i - 1));
                    SmokeTrails.Node p1 = nodes.get(i);
                    SmokeTrails.Node p2 = nodes.get(i + 1);
                    SmokeTrails.Node p3 = nodes.get(Math.min(count - 1, i + 2));
                    n = stretch(
                        t,
                        n,
                        p0.x,
                        p0.y,
                        p0.z,
                        p1.x,
                        p1.y,
                        p1.z,
                        p2.x,
                        p2.y,
                        p2.z,
                        p3.x,
                        p3.y,
                        p3.z,
                        p1.along,
                        p2.along,
                        (clock - p1.born) / life,
                        (clock - p2.born) / life,
                        p1.dense,
                        p2.dense,
                        lightAt(level, BlockPos.containing(p1.x, p1.y, p1.z))
                    );
                }

                t.kept = n;
                t.keptAt = clock;
                t.keptNodes = count;
            }

            int base = Math.max(0, count - 4);
            int m = count - base;

            for (int j = 0; j < m; j++) {
                SmokeTrails.Node node = nodes.get(base + j);
                NEW_X[j] = node.x;
                NEW_Y[j] = node.y;
                NEW_Z[j] = node.z;
                NEW_ALONG[j] = node.along;
                NEW_AGE[j] = (clock - node.born) / life;
                NEW_DENSE[j] = node.dense;
            }

            if (live) {
                Vec3 at = t.nozzle(partialTick);
                NEW_X[m - 1] = at.x;
                NEW_Y[m - 1] = at.y;
                NEW_Z[m - 1] = at.z;
                double dx = at.x - NEW_X[m - 2];
                double dy = at.y - NEW_Y[m - 2];
                double dz = at.z - NEW_Z[m - 2];
                NEW_ALONG[m - 1] = NEW_ALONG[m - 2] + Math.sqrt(dx * dx + dy * dy + dz * dz);
                NEW_AGE[m - 1] = -partialTick / life;
                NEW_DENSE[m - 1] = t.dense;
            }

            int n = t.kept;

            for (int i = fixed; i < count - 1; i++) {
                int j = i - base;
                int j0 = Math.max(0, j - 1);
                int j3 = Math.min(m - 1, j + 2);
                n = stretch(
                    t,
                    n,
                    NEW_X[j0],
                    NEW_Y[j0],
                    NEW_Z[j0],
                    NEW_X[j],
                    NEW_Y[j],
                    NEW_Z[j],
                    NEW_X[j + 1],
                    NEW_Y[j + 1],
                    NEW_Z[j + 1],
                    NEW_X[j3],
                    NEW_Y[j3],
                    NEW_Z[j3],
                    NEW_ALONG[j],
                    NEW_ALONG[j + 1],
                    NEW_AGE[j],
                    NEW_AGE[j + 1],
                    NEW_DENSE[j],
                    NEW_DENSE[j + 1],
                    lightAt(level, BlockPos.containing(NEW_X[j], NEW_Y[j], NEW_Z[j]))
                );
            }

            t.px[n] = NEW_X[m - 1];
            t.py[n] = NEW_Y[m - 1];
            t.pz[n] = NEW_Z[m - 1];
            t.pa[n] = NEW_ALONG[m - 1];
            t.pg[n] = NEW_AGE[m - 1];
            t.pd[n] = NEW_DENSE[m - 1];
            t.pl[n] = lightAt(level, BlockPos.containing(NEW_X[m - 1], NEW_Y[m - 1], NEW_Z[m - 1]));
            t.points = n + 1;
        }
    }

    private static int stretch(
        SmokeTrails.Trail t,
        int n,
        double x0,
        double y0,
        double z0,
        double x1,
        double y1,
        double z1,
        double x2,
        double y2,
        double z2,
        double x3,
        double y3,
        double z3,
        double along1,
        double along2,
        double age1,
        double age2,
        double dense1,
        double dense2,
        int light
    ) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double dz = z2 - z1;
        int pieces = Mth.clamp((int)Math.ceil(Math.sqrt(dx * dx + dy * dy + dz * dz) / 1.5), 1, 16);

        for (int k = 0; k < pieces; k++) {
            double s = (double)k / pieces;
            double s2 = s * s;
            double s3 = s2 * s;
            double a = -0.5 * s3 + s2 - 0.5 * s;
            double b = 1.5 * s3 - 2.5 * s2 + 1.0;
            double c = -1.5 * s3 + 2.0 * s2 + 0.5 * s;
            double d = 0.5 * s3 - 0.5 * s2;
            t.px[n] = a * x0 + b * x1 + c * x2 + d * x3;
            t.py[n] = a * y0 + b * y1 + c * y2 + d * y3;
            t.pz[n] = a * z0 + b * z1 + c * z2 + d * z3;
            t.pa[n] = Mth.lerp(s, along1, along2);
            t.pg[n] = Mth.lerp(s, age1, age2);
            t.pd[n] = Mth.lerp(s, dense1, dense2);
            t.pl[n] = light;
            n++;
        }

        return n;
    }

    private static void smoke(VertexConsumer vc, Matrix4f m, Camera camera, float partialTick, boolean far) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && !trails.isEmpty()) {
            if (!far) {
                puffsLeft = 30000;
            }

            Vec3 cam = camera.getPosition();
            float warmth = 0.25F + 0.75F * SkyGlow.night(partialTick);
            Smokes.Frame frame = Smokes.frame(m, camera, level, partialTick);
            boolean pixel = ClientConfig.ownBlasts();

            for (SmokeTrails.Trail t : trails) {
                if (!t.nodes.isEmpty() && farOff(t, cam, partialTick) == far && (!pixel || t.style != SmokeTrails.Style.MISSILE)) {
                    curve(t, level, partialTick);
                    if (t.points >= 2) {
                        puffs(vc, frame, t, warmth, partialTick);
                    }
                }
            }
        }
    }

    private static void puffs(VertexConsumer vc, Smokes.Frame frame, SmokeTrails.Trail t, float warmth, float partialTick) {
        SmokeTrails.Style style = t.style;
        double[] px = t.px;
        double[] py = t.py;
        double[] pz = t.pz;
        double[] pa = t.pa;
        double[] pg = t.pg;
        double[] pd = t.pd;
        int[] pl = t.pl;
        int count = t.points;
        double step = Math.max(0.08, style.step * t.thick);
        double least = farKind(t) ? 0.0022 : 0.0;
        double start = pa[0];
        double end = pa[count - 1];
        boolean burning = t.live() && t.flame > 0.0;
        double reach = burning ? 10.0 * t.size * Math.min(1.0, t.flame) : 0.0;
        double plume = burning && style == SmokeTrails.Style.MISSILE ? (torchy(t) ? 2.0 : 3.6) * t.size * (0.35 + 0.65 * Math.min(1.0, t.flame)) : 0.0;
        double older = (double)partialTick / style.life;
        boolean missile = style == SmokeTrails.Style.MISSILE;
        double widest = (style.width + style.spread) * t.thick * 2.5 * (missile ? 1.9380000000000002 : 1.0);
        double now = clock + partialTick;
        int seg = 0;
        int litFor = 0;
        boolean litKnown = false;
        long n = (long)Math.ceil(start / step);
        long last = (long)Math.floor(end / step);

        while (n <= last && puffsLeft > 0) {
            double a = n * step;

            while (seg < count - 2 && pa[seg + 1] < a) {
                seg++;
            }

            double span = pa[seg + 1] - pa[seg];
            double k = span > 1.0E-9 ? Mth.clamp((a - pa[seg]) / span, 0.0, 1.0) : 0.0;
            double cx = px[seg] + (px[seg + 1] - px[seg]) * k - frame.camX;
            double cy = py[seg] + (py[seg + 1] - py[seg]) * k - frame.camY;
            double cz = pz[seg] + (pz[seg + 1] - pz[seg]) * k - frame.camZ;
            double d = Math.sqrt(cx * cx + cy * cy + cz * cz);
            double out = frame.outside(cx, cy, cz) - Math.max(widest, d * least) * 2.0;
            if (out > 0.0) {
                n = Math.max(n + 1L, (long)Math.ceil((a + out / 4.0) / step));
                seg = stretchAt(pa, seg, count, n * step);
            } else {
                int sparse = d < 64.0 ? 0 : (d < 128.0 ? 1 : (d < 256.0 ? 2 : (d < 512.0 ? 3 : (d < 1024.0 ? 4 : 5))));
                long every = 1L << sparse;
                long id = n;
                if ((n & every - 1L) != 0L) {
                    n = n + every - 1L & -every;
                } else {
                    n += every;
                    double age = Math.max(0.0, pg[seg] + (pg[seg + 1] - pg[seg]) * k + older);
                    double dense = pd[seg] + (pd[seg + 1] - pd[seg]) * k;
                    if (!(dense <= 0.02)) {
                        double grow = Math.sqrt(age);
                        double swell = 1.0;
                        if (missile) {
                            grow *= 0.15 + 0.85 * smooth(0.0, 0.08, age);
                            swell = 1.0 + 0.14 * Math.sin(a * (Math.PI * 2) / (16.0 * t.thick) + t.knot);
                            if (t.launchedAt != Integer.MIN_VALUE) {
                                swell *= 1.0 + 0.7 * (1.0 - smooth(0.0, 30.0, now - age * style.life - t.launchedAt));
                            }
                        }

                        double radius = Math.max(
                            (style.width + style.spread * grow) * swell * t.thick * (1.0 + 0.3 * sparse) * (0.55 + 0.45 * dense), d * least
                        );
                        double thick = (1.0 - smooth(style.fadeFrom, 1.0, age))
                            * Mth.clamp(Math.min(a - start, end - a) / 2.5, 0.2, 1.0)
                            * (0.85 + 0.15 * Smokes.hash(id, t.salt + 4L))
                            * dense;
                        if (plume > 0.0) {
                            thick *= smooth(0.3 * plume, 0.9 * plume, end - a);
                        }

                        if (!(thick <= 0.02)) {
                            double stir = radius * 0.6;
                            cx += (Smokes.hash(id, t.salt + 1L) - 0.5) * stir;
                            cy += (Smokes.hash(id, t.salt + 2L) - 0.5) * stir;
                            cz += (Smokes.hash(id, t.salt + 3L) - 0.5) * stir;
                            if (!frame.unseen(cx, cy, cz, radius)) {
                                float warm = warm(a, end, reach) * warmth;
                                int light = lit(pl[seg], warm);
                                if (!litKnown || light != litFor) {
                                    frame.light(light, LIT);
                                    litFor = light;
                                    litKnown = true;
                                }

                                frame.puff(
                                    vc,
                                    cx,
                                    cy,
                                    cz,
                                    radius * (0.85 + 0.3 * Smokes.hash(id, t.salt + 5L)),
                                    Smokes.hash(id, t.salt),
                                    Mth.lerp(warm, style.shade, 1.0F) * LIT[0],
                                    Mth.lerp(warm, style.shade, 0.76F) * LIT[1],
                                    Mth.lerp(warm, style.shade, 0.48F) * LIT[2],
                                    (float)thick
                                );
                                puffsLeft--;
                            }
                        }
                    }
                }
            }
        }
    }

    private static int stretchAt(double[] along, int seg, int count, double a) {
        int low = seg;
        int high = count - 2;

        while (low < high) {
            int mid = low + high >>> 1;
            if (along[mid + 1] < a) {
                low = mid + 1;
            } else {
                high = mid;
            }
        }

        return low;
    }

    private static float warm(double along, double end, double reach) {
        return reach <= 0.0 ? 0.0F : 0.95F * (float)Math.pow(Mth.clamp(1.0 - (end - along) / reach, 0.0, 1.0), 1.5);
    }

    private static int lit(int light, float warm) {
        return warm <= 0.0F ? light : light & -65536 | Math.max((light & 65535) >> 4, Math.round(15.0F * warm)) << 4;
    }

    private static void spots(VertexConsumer vc, Matrix4f m, Camera camera, float partialTick) {
        Vec3 cam = camera.getPosition();
        Vec3 left = new Vec3(camera.getLeftVector());
        Vec3 up = new Vec3(camera.getUpVector());
        double drawn = Minecraft.getInstance().gameRenderer.getDepthFar() * 0.6;
        float night = SkyGlow.night(partialTick);

        for (SmokeTrails.Trail t : trails) {
            float light = motorLight(t);
            if (!(t.glare <= 0.0F) && !(light <= 0.0F)) {
                Vec3 c = motorAt(t, partialTick).subtract(cam);
                double d = c.length();
                if (!(d > 3200.0)) {
                    float flare = flare(t, partialTick);
                    float seen = torchy(t) && t.outFor < 0 ? (float)smooth(40.0, 160.0, d) : 1.0F;
                    float f = light * flare * seen;
                    if (!(f <= 0.01F)) {
                        double k = d > drawn ? drawn / d : 1.0;
                        double unit = Math.max(0.2 * t.size, d * 0.0075) * (0.75 + 0.25 * flare) * k;
                        float a = f * t.glare * Mth.lerp(night, 0.3F, 1.0F);
                        float warm = Mth.clamp((1.0F - flare) * 1.6F, 0.0F, 1.0F);
                        Vec3 at = c.scale(k);

                        for (int i = 0; i < SPOT_RADII.length; i++) {
                            double r = unit * SPOT_RADII[i];
                            int[] hot = SPOT_COLOURS[i];
                            int[] dim = SPOT_WARM[i];
                            Glows.oval(
                                vc,
                                m,
                                at,
                                left.scale(r),
                                up.scale(r),
                                mix(hot[0], dim[0], warm),
                                mix(hot[1], dim[1], warm),
                                mix(hot[2], dim[2], warm),
                                a * SPOT_A[i]
                            );
                        }
                    }
                }
            }
        }
    }

    private static float flare(SmokeTrails.Trail t, float partialTick) {
        float time = clock + partialTick;
        float dip = (float)smooth(0.55F, 0.95F, wobble(t, time / 3.0F, 1));
        return (1.0F - 0.55F * dip) * (1.0F - 0.2F * wobble(t, time / 1.5F, 2));
    }

    private static float wobble(SmokeTrails.Trail t, float x, int salt) {
        int i = Mth.floor(x);
        float e = x - i;
        e = e * e * (3.0F - 2.0F * e);
        return Mth.lerp(e, step(t, i, salt), step(t, i + 1, salt));
    }

    private static float step(SmokeTrails.Trail t, int i, int salt) {
        double v = Math.sin(i * 12.9898 + salt * 78.233 + t.phase[4] * 437.585) * 43758.5453;
        return (float)(v - Math.floor(v));
    }

    private static boolean open(Minecraft mc, Vec3 at) {
        if (mc.player != null && mc.level != null) {
            Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
            Vec3 to = at;
            double d = at.distanceTo(eye);
            if (d > 384.0) {
                to = eye.add(at.subtract(eye).scale(384.0 / d));
            }

            BlockHitResult hit = mc.level.clip(new ClipContext(eye, to, Block.VISUAL, Fluid.NONE, mc.player));
            return hit.getType() == Type.MISS;
        } else {
            return true;
        }
    }

    static float closeBy(double d) {
        return 1.0F - (float)smooth(150.0, 500.0, d);
    }

    private static double smooth(double from, double to, double x) {
        double t = Mth.clamp((x - from) / (to - from), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    interface MotorSink {
        void motor(Vec3 var1, double var2, double var4, float var6);
    }

    private static final class Node {
        double x;
        double y;
        double z;
        final double along;
        final int born;
        final double dense;

        Node(Vec3 at, double along, int born, double dense) {
            this.x = at.x;
            this.y = at.y;
            this.z = at.z;
            this.along = along;
            this.born = born;
            this.dense = dense;
        }
    }

    public static enum Style {
        MISSILE(320, 0.12, 0.55, 0.14, 0.3, 0.95F),
        JET(45, 0.05, 0.25, 0.08, 0.1, 0.97F),
        FLARE(150, 0.08, 0.45, 0.1, 0.3, 0.97F),
        WRECK(220, 0.2, 1.1, 0.18, 0.45, 0.17F);

        final int life;
        final double width;
        final double spread;
        final double step;
        final double fadeFrom;
        final float shade;

        private Style(int life, double width, double spread, double step, double fadeFrom, float shade) {
            this.life = life;
            this.width = width;
            this.spread = spread;
            this.step = step;
            this.fadeFrom = fadeFrom;
            this.shade = shade;
        }
    }

    private record Torch(Vec3 at, Vec3 dir, Vec3 side, double length, double width, float bright, double endOn) {
    }

    private static final class Trail {
        Entity source;
        final SmokeTrails.Style style;
        final int nozzle;
        final double side;
        final double lift;
        final double back;
        final double size;
        final double thick;
        double flame;
        double dense = 1.0;
        final float flameSeed = (float)Math.random();
        final long salt = (long)(Math.random() * 1.0E12);
        final List<SmokeTrails.Node> nodes = new ArrayList<>();
        double laidAt = -1.0;
        float glare;
        int burned;
        int outFor = -1;
        final double[] phase = new double[6];
        final int launchedAt;
        final boolean offTruck;
        final double knot = Math.random() * Math.PI * 2.0;
        int fed;
        double[] px = new double[0];
        double[] py = new double[0];
        double[] pz = new double[0];
        double[] pa = new double[0];
        double[] pg = new double[0];
        double[] pd = new double[0];
        int[] pl = new int[0];
        int points;
        int kept;
        int keptAt = -1;
        int keptNodes = -1;
        boolean keptLive;

        void room(int n) {
            if (this.px.length < n) {
                int size = Math.max(n, this.px.length * 2);
                this.px = Arrays.copyOf(this.px, size);
                this.py = Arrays.copyOf(this.py, size);
                this.pz = Arrays.copyOf(this.pz, size);
                this.pa = Arrays.copyOf(this.pa, size);
                this.pg = Arrays.copyOf(this.pg, size);
                this.pd = Arrays.copyOf(this.pd, size);
                this.pl = Arrays.copyOf(this.pl, size);
            }
        }

        Trail(Entity source, SmokeTrails.Style style, int nozzle, double lift, double back, double side, double size, double thick) {
            this.source = source;
            this.style = style;
            this.nozzle = nozzle;
            this.side = side;
            this.lift = lift;
            this.back = back;
            this.size = size;
            this.thick = thick;

            for (int i = 0; i < this.phase.length; i++) {
                this.phase[i] = Math.random() * Math.PI * 2.0;
            }

            this.offTruck = style == SmokeTrails.Style.MISSILE && source instanceof HimarsRocketEntity r && r.flownTicks() < 10;
            this.launchedAt = style != SmokeTrails.Style.MISSILE || this.offTruck
                ? Integer.MIN_VALUE
                : (
                    source instanceof StrelaMissileEntity missile
                        ? SmokeTrails.clock - missile.motorTicks()
                        : (
                            source instanceof HimarsRocketEntity rocket
                                ? SmokeTrails.clock - rocket.flownTicks()
                                : (
                                    source instanceof GuidedMunition m && m.getState() == GuidedMunition.State.LAUNCH
                                        ? SmokeTrails.clock - source.tickCount
                                        : Integer.MIN_VALUE
                                )
                        )
                );
        }

        boolean live() {
            return this.fed >= SmokeTrails.clock - 1 && !this.source.isRemoved();
        }

        Vec3 axis(float partialTick) {
            return Vec3.directionFromRotation(this.source.getViewXRot(partialTick), this.source.getViewYRot(partialTick));
        }

        Vec3 nozzle(float partialTick) {
            if (this.source instanceof Su24mEntity jet) {
                return this.jetNozzle(jet, partialTick);
            } else {
                Vec3 axis = this.axis(partialTick);
                Vec3 at = this.source.getPosition(partialTick).add(0.0, this.lift, 0.0).subtract(axis.scale(this.back));
                if (this.side != 0.0) {
                    Vec3 right = axis.cross(new Vec3(0.0, 1.0, 0.0));
                    if (right.lengthSqr() > 1.0E-6) {
                        right = right.normalize();
                        if (this.source instanceof Banked banked) {
                            Vec3 up = right.cross(axis);
                            float b = banked.bank(partialTick) * (float) (Math.PI / 180.0);
                            right = right.scale(Mth.cos(b)).subtract(up.scale(Mth.sin(b)));
                        }

                        at = at.add(right.scale(this.side));
                    }
                }

                return at;
            }
        }

        private Vec3 jetNozzle(Su24mEntity jet, float partialTick) {
            float yaw = this.source.getViewYRot(partialTick) * (float) (Math.PI / 180.0);
            float b = jet.bank(partialTick) * (float) (Math.PI / 180.0);
            double middle = jet.airframe().centerY();
            Vec3 axis = this.axis(partialTick);
            Vec3 flat = new Vec3(-Mth.cos(yaw), 0.0, -Mth.sin(yaw));
            Vec3 over = flat.cross(axis);
            Vec3 right = flat.scale(Mth.cos(b)).subtract(over.scale(Mth.sin(b)));
            Vec3 up = over.scale(Mth.cos(b)).add(flat.scale(Mth.sin(b)));
            return this.source
                .getPosition(partialTick)
                .add(0.0, middle, 0.0)
                .add(up.scale(this.lift - middle))
                .add(right.scale(this.side))
                .subtract(axis.scale(this.back));
        }

        double sway(double along, int axis) {
            return Math.sin(along * 0.2731819698773733 + this.phase[axis]) + 0.6 * Math.sin(along * (Math.PI * 2.0 / 9.0) + this.phase[axis + 3]);
        }
    }
}
