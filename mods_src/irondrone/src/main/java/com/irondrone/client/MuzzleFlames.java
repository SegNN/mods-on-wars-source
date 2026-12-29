package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

public final class MuzzleFlames {
    private static final List<MuzzleFlames.Tongue> tongues = new ArrayList<>();
    private static final List<MuzzleFlames.Ball> balls = new ArrayList<>();
    private static final int MOST = 400;
    private static final double SEEN = 640.0;
    private static final int STEPS = 12;
    private static final double[] PROFILE = new double[13];
    private static final float[] HEAT;
    private static final int[][] COLOUR;
    private static long ticks;

    private MuzzleFlames() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            ticks++;
            if (Minecraft.getInstance().level == null) {
                tongues.clear();
                balls.clear();
            } else {
                tongues.removeIf(f -> (float)(ticks - f.start()) > f.life() + 1.0F);
                balls.removeIf(b -> (float)(ticks - b.start()) > b.life() + 1.0F);
            }
        });
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == Stage.AFTER_WEATHER) {
                render(Glows.view(event.getCamera()), event.getCamera(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
            }
        });
    }

    public static void gun(Vec3 muzzle, Vec3 dir, Vec3 side, float scale) {
        RandomSource r = RandomSource.create();
        Vec3 over = side.cross(dir).normalize();
        add(new MuzzleFlames.Tongue(muzzle, dir, 6.5F * scale, 3.0F * scale, ticks, 5.0F, 1.0F, r.nextFloat()));
        add(new MuzzleFlames.Tongue(muzzle, dir, 3.6F * scale, 1.3F * scale, ticks, 3.5F, 1.4F, r.nextFloat()));

        for (int i = 0; i < 3; i++) {
            Vec3 d = dir.add(side.scale(r.nextGaussian() * 0.16)).add(over.scale(r.nextGaussian() * 0.16)).normalize();
            add(
                new MuzzleFlames.Tongue(
                    muzzle.add(dir.scale(0.4)),
                    d,
                    (3.5F + r.nextFloat() * 2.5F) * scale,
                    (1.0F + r.nextFloat() * 0.6F) * scale,
                    ticks,
                    3.5F + r.nextFloat() * 1.5F,
                    0.85F,
                    r.nextFloat()
                )
            );
        }

        for (int s = -1; s <= 1; s += 2) {
            Vec3 jet = side.scale(s).add(dir.scale(0.3)).add(over.scale(r.nextGaussian() * 0.08)).normalize();
            add(
                new MuzzleFlames.Tongue(
                    muzzle.subtract(dir.scale(0.15)), jet, (2.6F + r.nextFloat() * 0.8F) * scale, 1.2F * scale, ticks, 4.0F, 1.05F, r.nextFloat()
                )
            );
            Vec3 aft = side.scale(s).subtract(dir.scale(0.15)).add(over.scale(r.nextGaussian() * 0.08)).normalize();
            add(
                new MuzzleFlames.Tongue(
                    muzzle.subtract(dir.scale(0.45)), aft, (1.6F + r.nextFloat() * 0.6F) * scale, 0.8F * scale, ticks, 3.0F, 0.95F, r.nextFloat()
                )
            );
        }

        balls.add(new MuzzleFlames.Ball(muzzle.add(dir.scale(1.6 * scale)), 2.8F * scale, ticks, 4.0F, 1.2F));
        balls.add(new MuzzleFlames.Ball(muzzle.add(dir.scale(2.2 * scale)), 7.0F * scale, ticks, 3.5F, 0.6F));
        trim();
    }

    public static void rocket(Vec3 mouth, Vec3 dir, Vec3 rear, double groundY) {
        RandomSource r = RandomSource.create();
        Vec3 back = dir.scale(-1.0);
        add(new MuzzleFlames.Tongue(rear, back, 8.0F, 2.2F, ticks, 9.0F, 1.0F, r.nextFloat()));
        add(new MuzzleFlames.Tongue(rear, back, 4.5F, 0.9F, ticks, 7.0F, 1.4F, r.nextFloat()));

        for (int i = 0; i < 2; i++) {
            Vec3 d = back.add(r.nextGaussian() * 0.12, r.nextGaussian() * 0.12, r.nextGaussian() * 0.12).normalize();
            add(new MuzzleFlames.Tongue(rear, d, 5.0F + r.nextFloat() * 2.0F, 1.4F, ticks, 7.0F + r.nextFloat() * 3.0F, 0.85F, r.nextFloat()));
        }

        balls.add(new MuzzleFlames.Ball(rear.add(back.scale(1.2)), 3.5F, ticks, 6.0F, 1.1F));
        balls.add(new MuzzleFlames.Ball(rear.add(back.scale(2.0)), 9.0F, ticks, 5.0F, 0.5F));
        if (back.y < -0.05) {
            double t = (rear.y - groundY) / -back.y;
            if (t < 12.0) {
                Vec3 hit = rear.add(back.scale(t));
                Vec3 at = new Vec3(hit.x, groundY + 0.3, hit.z);
                Vec3 flat = new Vec3(back.x, 0.0, back.z);
                double level = flat.length();
                flat = level > 0.001 ? flat.scale(1.0 / level) : new Vec3(1.0, 0.0, 0.0);
                float reach = (float)Math.max(0.35, 1.0 - t / 12.0);
                boolean fan = level > 0.2;
                int n = fan ? 5 : 8;

                for (int i = 0; i < n; i++) {
                    double a = fan ? Math.toRadians(-75.0 + 150.0 * i / (n - 1)) + r.nextGaussian() * 0.12 : (Math.PI * 2) * i / n;
                    Vec3 d = new Vec3(flat.x * Math.cos(a) - flat.z * Math.sin(a), 0.06, flat.x * Math.sin(a) + flat.z * Math.cos(a)).normalize();
                    double off = fan ? Math.abs(a) / Math.toRadians(75.0) : 0.5;
                    float len = (float)((4.5 + r.nextFloat() * 2.0F) * (1.0 - 0.4 * off) * reach);
                    add(new MuzzleFlames.Tongue(at, d, len, 1.8F * reach, ticks + 1L, 10.0F, 0.8F, r.nextFloat()));
                }

                balls.add(new MuzzleFlames.Ball(at.add(0.0, 0.5, 0.0), 5.0F * reach, ticks + 1L, 8.0F, 0.7F));
            }
        }

        add(new MuzzleFlames.Tongue(mouth, dir, 3.2F, 1.2F, ticks, 3.5F, 1.1F, r.nextFloat()));
        balls.add(new MuzzleFlames.Ball(mouth.add(dir.scale(0.8)), 2.6F, ticks, 3.5F, 1.0F));
        trim();
    }

    private static void add(MuzzleFlames.Tongue f) {
        tongues.add(f);
    }

    private static void trim() {
        while (tongues.size() > 400) {
            tongues.remove(0);
        }

        while (balls.size() > 100) {
            balls.remove(0);
        }
    }

    private static float strength(float age, float t) {
        return Math.min(1.0F, (age + 0.3F) / 0.8F) * (float)Math.pow(1.0F - t, 1.6);
    }

    private static void render(Matrix4f m, Camera camera, float partial) {
        if ((!tongues.isEmpty() || !balls.isEmpty()) && Glows.ready()) {
            Minecraft mc = Minecraft.getInstance();
            Vec3 cam = camera.getPosition();
            Vec3 left = new Vec3(camera.getLeftVector());
            Vec3 up = new Vec3(camera.getUpVector());
            double far = Math.min(640.0, mc.gameRenderer.getDepthFar() * 0.9);
            BufferSource buffers = mc.renderBuffers().bufferSource();
            VertexConsumer vc = AfterShaders.buffer(buffers, Glows.WORLD);

            for (MuzzleFlames.Ball b : balls) {
                float age = (float)(ticks - b.start()) + partial;
                float t = age / b.life();
                Vec3 c = b.at().subtract(cam);
                if (!(age < 0.0F) && !(t >= 1.0F) && !(c.lengthSqr() > far * far)) {
                    int[] rgb = colour(b.heat() * (1.0F - 0.6F * t));
                    double size = b.size() * (0.75 + 0.35 * Math.min(1.0F, age / 1.5F));
                    Glows.oval(vc, m, c, left.scale(size), up.scale(size), rgb[0], rgb[1], rgb[2], Math.min(1.0F, 0.9F * strength(age, t)));
                }
            }

            for (MuzzleFlames.Tongue f : tongues) {
                float age = (float)(ticks - f.start()) + partial;
                float t = age / f.life();
                Vec3 root = f.root().subtract(cam);
                if (!(age < 0.0F) && !(t >= 1.0F) && !(root.lengthSqr() > far * far)) {
                    tongue(vc, m, root, f, age, t);
                }
            }

            AfterShaders.endBatch(buffers, Glows.WORLD);
        }
    }

    private static void tongue(VertexConsumer vc, Matrix4f m, Vec3 root, MuzzleFlames.Tongue f, float age, float t) {
        float k = strength(age, t);
        if (!(k < 0.01F)) {
            Vec3 dir = f.dir();
            double length = f.length() * (0.45 + 0.55 * Math.min(1.0, (age + 0.4) / 1.4)) * (1.0 + 0.12 * t);
            double width = f.width() * (0.8 + 0.35 * t);
            Vec3 centre = root.add(dir.scale(length * 0.5));
            Vec3 side = dir.cross(centre);
            if (side.lengthSqr() < 1.0E-8 * Math.max(1.0, centre.lengthSqr())) {
                side = dir.cross(Math.abs(dir.y) < 0.9 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0));
            }

            side = side.normalize();
            float heat = f.heat() * (1.0F - 0.65F * t);
            double phase = f.seed() * 40.0F;
            Vec3[] mid = new Vec3[13];
            Vec3[] across = new Vec3[13];
            int[][] rgb = new int[13][];
            int[] alpha = new int[13];

            for (int i = 0; i <= 12; i++) {
                double u = i / 12.0;
                double rag = 1.0 + 0.2 * Math.sin(u * 9.0 + phase + age * 1.9) + 0.12 * Math.sin(u * 21.0 - phase * 1.7 - age * 2.6);
                mid[i] = root.add(dir.scale(length * u));
                across[i] = side.scale(0.5 * width * PROFILE[i] * rag);
                rgb[i] = colour(heat * (float)(1.0 - 0.8 * u));
                alpha[i] = Math.round(255.0F * Math.min(1.0F, k * (float)(Math.min(1.0, 0.55 + u * 4.0) * (1.0 - Math.pow(u, 2.2)))));
            }

            for (int i = 0; i < 12; i++) {
                for (int s = -1; s <= 1; s += 2) {
                    Vec3 a0 = mid[i];
                    Vec3 a1 = mid[i + 1];
                    Vec3 b0 = a0.add(across[i].scale(s * 0.5));
                    Vec3 b1 = a1.add(across[i + 1].scale(s * 0.5));
                    Vec3 c0 = a0.add(across[i].scale(s));
                    Vec3 c1 = a1.add(across[i + 1].scale(s));
                    int h0 = Math.round(alpha[i] * 0.6F);
                    int h1 = Math.round(alpha[i + 1] * 0.6F);
                    quad(vc, m, a0, rgb[i], alpha[i], b0, rgb[i], h0, b1, rgb[i + 1], h1, a1, rgb[i + 1], alpha[i + 1]);
                    quad(vc, m, b0, rgb[i], h0, c0, rgb[i], 0, c1, rgb[i + 1], 0, b1, rgb[i + 1], h1);
                }
            }
        }
    }

    private static void quad(
        VertexConsumer vc, Matrix4f m, Vec3 p0, int[] c0, int a0, Vec3 p1, int[] c1, int a1, Vec3 p2, int[] c2, int a2, Vec3 p3, int[] c3, int a3
    ) {
        vertex(vc, m, p0, c0, a0);
        vertex(vc, m, p1, c1, a1);
        vertex(vc, m, p2, c2, a2);
        vertex(vc, m, p0, c0, a0);
        vertex(vc, m, p2, c2, a2);
        vertex(vc, m, p3, c3, a3);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Vec3 p, int[] c, int a) {
        Glows.plain(vc, m, p, c[0], c[1], c[2], a);
    }

    private static int[] colour(float heat) {
        if (heat <= HEAT[0]) {
            return COLOUR[0];
        } else {
            for (int i = 1; i < HEAT.length; i++) {
                if (heat <= HEAT[i]) {
                    float w = (heat - HEAT[i - 1]) / (HEAT[i] - HEAT[i - 1]);
                    int[] a = COLOUR[i - 1];
                    int[] b = COLOUR[i];
                    return new int[]{Math.round(a[0] + (b[0] - a[0]) * w), Math.round(a[1] + (b[1] - a[1]) * w), Math.round(a[2] + (b[2] - a[2]) * w)};
                }
            }

            return COLOUR[COLOUR.length - 1];
        }
    }

    static {
        double most = 0.0;

        for (int i = 0; i <= 12; i++) {
            double u = i / 12.0;
            PROFILE[i] = (0.18 + 0.82 * Math.pow(u, 0.45)) * Math.pow(1.0 - u, 0.8);
            most = Math.max(most, PROFILE[i]);
        }

        for (int i = 0; i <= 12; i++) {
            PROFILE[i] = PROFILE[i] / most;
        }

        HEAT = new float[]{0.0F, 0.2F, 0.4F, 0.65F, 0.85F, 1.05F, 1.3F};
        COLOUR = new int[][]{{90, 20, 8}, {200, 60, 18}, {255, 120, 35}, {255, 185, 80}, {255, 230, 150}, {255, 248, 222}, {255, 255, 245}};
    }

    private record Ball(Vec3 at, float size, long start, float life, float heat) {
    }

    private record Tongue(Vec3 root, Vec3 dir, float length, float width, long start, float life, float heat, float seed) {
    }
}
