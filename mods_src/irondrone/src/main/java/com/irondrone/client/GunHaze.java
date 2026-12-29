package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

public final class GunHaze {
    private static final float R = 0.85F;
    private static final float G = 0.86F;
    private static final float B = 0.88F;
    private static final int MOST = 900;
    private static final double REACH = 384.0;
    private static final double NEAR_CLEAR = 1.5;
    private static final List<GunHaze.Puff> PUFFS = new ArrayList<>();
    private static final List<GunHaze.Puff> SHOWN = new ArrayList<>();
    private static final float[] LIT = new float[3];

    private GunHaze() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        WorldLeft.then(PUFFS::clear);
        Smokes.addHaze(GunHaze::draw);
    }

    public static void mg(Vec3 muzzle, Vec3 dir, RandomSource r) {
        if (r.nextFloat() < 0.75F && near(muzzle)) {
            add(
                muzzle.add(dir.scale(0.25)).add(jitter(r, 0.04)),
                dir.scale(0.09 + r.nextDouble() * 0.07).add(jitter(r, 0.02)),
                0.16 + r.nextDouble() * 0.08,
                36 + r.nextInt(20),
                3.0,
                0.3F,
                0.82,
                0.0012,
                r
            );
        }
    }

    public static void cannon(Vec3 muzzle, Vec3 dir, RandomSource r) {
        if (near(muzzle)) {
            add(
                muzzle.add(dir.scale(0.3)).add(jitter(r, 0.05)),
                dir.scale(0.12 + r.nextDouble() * 0.1).add(jitter(r, 0.025)),
                0.24 + r.nextDouble() * 0.1,
                44 + r.nextInt(24),
                3.2,
                0.34F,
                0.82,
                0.0012,
                r
            );
        }
    }

    public static void howitzer(Vec3 muzzle, Vec3 dir, Vec3 side, RandomSource r) {
        if (near(muzzle)) {
            for (int i = 0; i < 12; i++) {
                add(
                    muzzle.add(dir.scale(r.nextDouble() * 1.5)),
                    dir.scale(0.12 + r.nextDouble() * 0.35).add(jitter(r, 0.05)),
                    0.7 + r.nextDouble() * 0.5,
                    110 + r.nextInt(70),
                    2.4,
                    0.36F,
                    0.9,
                    0.002,
                    r
                );
            }

            for (int s = -1; s <= 1; s += 2) {
                for (int i = 0; i < 4; i++) {
                    add(
                        muzzle.add(side.scale(s * 0.3)),
                        side.scale(s * (0.18 + r.nextDouble() * 0.2)).add(dir.scale(0.05)).add(jitter(r, 0.03)),
                        0.5 + r.nextDouble() * 0.3,
                        90 + r.nextInt(50),
                        2.2,
                        0.32F,
                        0.9,
                        0.002,
                        r
                    );
                }
            }
        }
    }

    private static boolean near(Vec3 at) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(at) < 147456.0;
    }

    private static Vec3 jitter(RandomSource r, double amount) {
        return new Vec3(r.nextGaussian() * amount, r.nextGaussian() * amount, r.nextGaussian() * amount);
    }

    private static void add(Vec3 at, Vec3 v, double r0, int life, double grow, float thick, double keep, double lift, RandomSource r) {
        if (PUFFS.size() < 900) {
            GunHaze.Puff p = new GunHaze.Puff(at, v, r0, life, grow, thick, keep, lift, r);
            ClientLevel level = Minecraft.getInstance().level;
            p.light = level == null ? 15728880 : LevelRenderer.getLightColor(level, BlockPos.containing(p.x, p.y, p.z));
            PUFFS.add(p);
        }
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            PUFFS.clear();
        } else if (!mc.isPaused() && !PUFFS.isEmpty()) {
            PUFFS.removeIf(px -> ++px.age >= px.life);

            for (GunHaze.Puff p : PUFFS) {
                p.xo = p.x;
                p.yo = p.y;
                p.zo = p.z;
                p.vy = p.vy + p.lift;
                p.x = p.x + p.vx;
                p.y = p.y + p.vy;
                p.z = p.z + p.vz;
                p.vx = p.vx * p.keep + Wind.x;
                p.vy = p.vy * p.keep;
                p.vz = p.vz * p.keep + Wind.z;
                if ((p.age & 3) == 0) {
                    p.light = LevelRenderer.getLightColor(level, BlockPos.containing(p.x, p.y, p.z));
                }
            }
        }
    }

    private static void draw(VertexConsumer vc, Matrix4f m, Camera camera, float partialTick) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && !PUFFS.isEmpty()) {
            Smokes.Frame frame = Smokes.frame(m, camera, level, partialTick);
            SHOWN.clear();

            for (GunHaze.Puff p : PUFFS) {
                double cx = Mth.lerp(partialTick, p.xo, p.x) - frame.camX;
                double cy = Mth.lerp(partialTick, p.yo, p.y) - frame.camY;
                double cz = Mth.lerp(partialTick, p.zo, p.z) - frame.camZ;
                if (!frame.unseen(cx, cy, cz, p.size(partialTick))) {
                    SHOWN.add(p);
                }
            }

            double camX = frame.camX;
            double camY = frame.camY;
            double camZ = frame.camZ;
            SHOWN.sort((ax, b) -> Double.compare(far(b, camX, camY, camZ), far(ax, camX, camY, camZ)));

            for (GunHaze.Puff px : SHOWN) {
                double cx = Mth.lerp(partialTick, px.xo, px.x) - camX;
                double cy = Mth.lerp(partialTick, px.yo, px.y) - camY;
                double cz = Mth.lerp(partialTick, px.zo, px.z) - camZ;
                double size = px.size(partialTick);
                double d = Math.sqrt(cx * cx + cy * cy + cz * cz);
                float clear = (float)Mth.clamp((d - size * 0.5 - 1.5 + 0.5) / 0.8, 0.0, 1.0);
                float a = px.thickness(partialTick) * clear;
                if (!(a <= 0.01F)) {
                    frame.light(px.light, LIT);
                    frame.puff(vc, cx, cy, cz, size, px.seed, 0.85F * px.shade * LIT[0], 0.86F * px.shade * LIT[1], 0.88F * px.shade * LIT[2], a);
                }
            }

            SHOWN.clear();
        }
    }

    private static double far(GunHaze.Puff p, double camX, double camY, double camZ) {
        double dx = p.x - camX;
        double dy = p.y - camY;
        double dz = p.z - camZ;
        return dx * dx + dy * dy + dz * dz;
    }

    private static final class Puff {
        double x;
        double y;
        double z;
        double xo;
        double yo;
        double zo;
        double vx;
        double vy;
        double vz;
        final double r0;
        final double grow;
        final double keep;
        final double lift;
        final int life;
        final float thick;
        final float seed;
        final float shade;
        int age;
        int light;

        Puff(Vec3 at, Vec3 v, double r0, int life, double grow, float thick, double keep, double lift, RandomSource r) {
            this.x = this.xo = at.x;
            this.y = this.yo = at.y;
            this.z = this.zo = at.z;
            this.vx = v.x;
            this.vy = v.y;
            this.vz = v.z;
            this.r0 = r0;
            this.life = Math.max(2, life);
            this.grow = grow;
            this.thick = thick;
            this.keep = keep;
            this.lift = lift;
            this.seed = r.nextFloat();
            this.shade = 0.95F + r.nextFloat() * 0.07F;
        }

        double size(float partialTick) {
            double l = Mth.clamp((this.age + partialTick) / this.life, 0.0F, 1.0F);
            return this.r0 * (1.0 + this.grow * (1.0 - (1.0 - l) * (1.0 - l)));
        }

        float thickness(float partialTick) {
            double l = Mth.clamp((this.age + partialTick) / this.life, 0.0F, 1.0F);
            return (float)(this.thick * Math.min(1.0F, (this.age + partialTick + 1.0F) / 3.0F) * Math.pow(1.0 - l, 1.2));
        }
    }
}
