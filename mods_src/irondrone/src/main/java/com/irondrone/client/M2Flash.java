package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public final class M2Flash {
    private static final List<M2Flash.Shot> SHOTS = new ArrayList<>();
    private static long ticks;
    private static final double SLOT = Math.toRadians(55.0);
    private static final double SIDE_LONG = 0.32;
    private static final double SIDE_WIDE = 0.075;
    private static final double AHEAD_LONG = 0.2;
    private static final double AHEAD_WIDE = 0.06;
    private static final double SECOND = 0.6;
    private static final int[][] HOT = new int[][]{{255, 250, 222}, {255, 210, 92}, {255, 140, 46}};
    private static final int[][] WARM = new int[][]{{255, 226, 140}, {255, 160, 60}, {214, 84, 32}};
    private static final double SEEN = 512.0;
    private static final int MOST = 64;

    private M2Flash() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            ticks++;
            if (Minecraft.getInstance().level == null) {
                SHOTS.clear();
            } else {
                SHOTS.removeIf(s -> ticks - s.start() > 2L);
            }
        });
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == Stage.AFTER_WEATHER) {
                render(Glows.view(event.getCamera()), event.getCamera(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
            }
        });
    }

    public static void shot(@Nullable Entity gun, Vec3 muzzle, Vec3 dir) {
        Vec3 side = new Vec3(-dir.z, 0.0, dir.x);
        side = side.lengthSqr() < 1.0E-6 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
        Vec3 off = gun == null ? Vec3.ZERO : muzzle.subtract(gun.position());
        SHOTS.add(new M2Flash.Shot(gun, off, muzzle, dir.normalize(), side, ticks, (float)Math.random()));

        while (SHOTS.size() > 64) {
            SHOTS.remove(0);
        }
    }

    private static void render(Matrix4f m, Camera camera, float partial) {
        if (!SHOTS.isEmpty() && Glows.flatReady()) {
            Minecraft mc = Minecraft.getInstance();
            Vec3 cam = camera.getPosition();
            Vec3 left = new Vec3(camera.getLeftVector());
            Vec3 up = new Vec3(camera.getUpVector());
            Vec3 right = left.scale(-1.0);
            BufferSource buffers = mc.renderBuffers().bufferSource();
            VertexConsumer vc = null;

            for (M2Flash.Shot s : SHOTS) {
                float age = (float)(ticks - s.start()) + partial;
                if (!(age < 0.0F) && !(age >= 2.0F)) {
                    Vec3 muzzle = s.gun() != null && !s.gun().isRemoved() ? s.gun().getPosition(partial).add(s.off()) : s.at();
                    Vec3 root = muzzle.subtract(cam);
                    if (!(root.lengthSqr() > 262144.0)) {
                        if (vc == null) {
                            vc = AfterShaders.buffer(buffers, Glows.FLAT);
                        }

                        boolean first = age < 1.0F;
                        double k = first ? 1.0 : 0.6;
                        int[][] pal = first ? HOT : WARM;
                        Vec3 d = s.dir();

                        for (int side = -1; side <= 1; side += 2) {
                            Vec3 jet = d.scale(Math.cos(SLOT)).add(s.side().scale(side * Math.sin(SLOT))).normalize();
                            tongue(vc, m, root.add(d.scale(0.04)), jet, 0.32 * k, 0.075 * k, s.seed() + side * 0.17F, pal, right, up);
                        }

                        tongue(vc, m, root, d, 0.2 * k, 0.06 * k, s.seed() + 0.7F, pal, right, up);
                    }
                }
            }

            if (vc != null) {
                AfterShaders.endBatch(buffers, Glows.FLAT);
            }
        }
    }

    private static void tongue(VertexConsumer vc, Matrix4f m, Vec3 root, Vec3 dir, double length, double wide, float seed, int[][] pal, Vec3 right, Vec3 up) {
        double ax = dir.dot(right);
        double ay = dir.dot(up);
        double seen = Math.sqrt(ax * ax + ay * ay);
        double ang = Math.atan2(ay, ax);
        double ca = Math.cos(ang);
        double sa = Math.sin(ang);
        double l = Math.max(length * seen, wide * 1.1);
        int n = (int)Math.ceil((Math.max(l, wide) + 0.1) * 16.0);

        for (int j = 0; j < 2 * n; j++) {
            double y = (n - j - 0.5) / 16.0;
            int runFrom = -1;
            int[] runColour = null;

            for (int i = 0; i <= 2 * n; i++) {
                int[] colour = null;
                if (i < 2 * n) {
                    double x = (i + 0.5 - n) / 16.0;
                    double a = x * ca + y * sa;
                    double b = -x * sa + y * ca;
                    if (a >= -0.04 && a <= l) {
                        double t = Math.min(1.0, Math.max(0.0, a / l));
                        double h = hash12((float)Math.round(a * 16.0) + seed * 31.0F, 7.0F + seed * 13.0F);
                        double half = wide * Math.pow(1.0 - t, 0.6) * (0.65 + 0.7 * h) + 0.03;
                        if (Math.abs(b) <= half) {
                            double q = Math.max(Math.abs(b) / half, t);
                            colour = q < 0.45 ? pal[0] : (q < 0.75 ? pal[1] : pal[2]);
                        }
                    }
                }

                if (colour != runColour) {
                    if (runColour != null) {
                        cells(vc, m, root, right, up, (runFrom - n) / 16.0, (i - n) / 16.0, (n - j - 1) / 16.0, (n - j) / 16.0, runColour);
                    }

                    runFrom = i;
                    runColour = colour;
                }
            }
        }
    }

    private static void cells(VertexConsumer vc, Matrix4f m, Vec3 root, Vec3 right, Vec3 up, double x0, double x1, double y0, double y1, int[] c) {
        Vec3 p00 = root.add(right.scale(x0)).add(up.scale(y0));
        Vec3 p10 = root.add(right.scale(x1)).add(up.scale(y0));
        Vec3 p11 = root.add(right.scale(x1)).add(up.scale(y1));
        Vec3 p01 = root.add(right.scale(x0)).add(up.scale(y1));
        Glows.flat(vc, m, p00, c[0], c[1], c[2], 255);
        Glows.flat(vc, m, p10, c[0], c[1], c[2], 255);
        Glows.flat(vc, m, p11, c[0], c[1], c[2], 255);
        Glows.flat(vc, m, p00, c[0], c[1], c[2], 255);
        Glows.flat(vc, m, p11, c[0], c[1], c[2], 255);
        Glows.flat(vc, m, p01, c[0], c[1], c[2], 255);
    }

    private static double hash12(double x, double y) {
        double a = frac(x * 0.1031);
        double b = frac(y * 0.1031);
        double c = frac(x * 0.1031);
        double d = a * (b + 33.33) + b * (c + 33.33) + c * (a + 33.33);
        a += d;
        b += d;
        c += d;
        return frac((a + b) * c);
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }

    private record Shot(@Nullable Entity gun, Vec3 off, Vec3 at, Vec3 dir, Vec3 side, long start, float seed) {
    }
}
