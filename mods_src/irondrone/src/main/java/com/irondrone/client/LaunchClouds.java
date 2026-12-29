package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

public final class LaunchClouds {
    private static final int PUFFS = 16;
    private static final int LIFE = 150;
    private static final int WISP_LIFE = 60;
    private static final double FADE = 0.35;
    private static final float SHADE = 0.95F;
    private static final float[] MOTOR = new float[]{1.0F, 0.82F, 0.6F};
    private static final double GLOWS = 0.05;
    private static final double RISE = 0.008;
    private static final double DRIFT = 10.0;
    private static final List<LaunchClouds.Cloud> clouds = new ArrayList<>();

    private LaunchClouds() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        WorldLeft.then(clouds::clear);
        Smokes.add((vc, m, camera, partialTick, far) -> {
            if (!far) {
                smoke(vc, m, camera, partialTick);
            }
        });
    }

    public static void add(Vec3 at, double size) {
        if (ClientConfig.ownBlasts()) {
            PixelBlasts.launchCloud(at, size);
        } else {
            clouds.add(new LaunchClouds.Cloud(at, size, 150));
        }
    }

    public static void wisp(Vec3 at, double size) {
        if (ClientConfig.ownBlasts()) {
            PixelBlasts.launchWisp(at, size);
        } else {
            clouds.add(new LaunchClouds.Cloud(at, size * 0.6, 60));
        }
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            clouds.clear();
        } else if (!mc.isPaused()) {
            clouds.removeIf(cx -> ++cx.age >= cx.life);

            for (LaunchClouds.Cloud c : clouds) {
                c.xo = c.x;
                c.yo = c.y;
                c.zo = c.z;
                double taken = Math.min(1.0, c.age / 30.0);
                c.x = c.x + Wind.x * 10.0 * taken;
                c.y += 0.008 * taken;
                c.z = c.z + Wind.z * 10.0 * taken;
            }
        }
    }

    private static void smoke(VertexConsumer vc, Matrix4f m, Camera camera, float partialTick) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && !clouds.isEmpty()) {
            Vec3 cam = camera.getPosition();

            for (LaunchClouds.Cloud c : clouds) {
                double life = Math.min(1.0F, (c.age + partialTick) / c.life);
                double out = 0.45 + 0.55 * (1.0 - Math.pow(1.0 - life, 3.0));
                double swell = 0.55 + 0.6 * Math.sqrt(life);
                float thick = (float)Mth.clamp((1.0 - life) / 0.35, 0.0, 1.0);
                float k = (float)Mth.clamp(life / 0.05, 0.0, 1.0);
                int light = LevelRenderer.getLightColor(level, BlockPos.containing(c.x, c.y, c.z));
                if (life < 0.05) {
                    light = LightTexture.pack(15, LightTexture.sky(light));
                }

                float[] lit = Smokes.light(level, light, partialTick);
                float r = Mth.lerp(k, MOTOR[0], 0.95F) * lit[0];
                float g = Mth.lerp(k, MOTOR[1], 0.95F) * lit[1];
                float b = Mth.lerp(k, MOTOR[2], 0.95F) * lit[2];
                Vec3 middle = new Vec3(Mth.lerp(partialTick, c.xo, c.x), Mth.lerp(partialTick, c.yo, c.y), Mth.lerp(partialTick, c.zo, c.z)).subtract(cam);

                for (int i = 0; i < 16; i++) {
                    double[] p = c.puffs;
                    Vec3 at = middle.add(p[i * 5] * c.size * out, p[i * 5 + 1] * c.size * (0.7 + 0.3 * out), p[i * 5 + 2] * c.size * out);
                    Smokes.puff(vc, m, camera, at, p[i * 5 + 3] * c.size * swell, (float)p[i * 5 + 4], r, g, b, thick * (0.8F + 0.2F * (float)p[i * 5 + 4]));
                }
            }
        }
    }

    private static final class Cloud {
        double x;
        double y;
        double z;
        double xo;
        double yo;
        double zo;
        final double size;
        final int life;
        final double[] puffs = new double[80];
        int age;

        Cloud(Vec3 at, double size, int life) {
            this.life = life;
            this.x = this.xo = at.x;
            this.y = this.yo = at.y;
            this.z = this.zo = at.z;
            this.size = size;

            for (int i = 0; i < 16; i++) {
                double a = Math.random() * Math.PI * 2.0;
                double out = Math.sqrt(Math.random()) * 0.72;
                this.puffs[i * 5] = Math.cos(a) * out;
                this.puffs[i * 5 + 1] = -0.32 + Math.random() * 0.42 - out * 0.25;
                this.puffs[i * 5 + 2] = Math.sin(a) * out;
                this.puffs[i * 5 + 3] = 0.2 + Math.random() * 0.14 + (0.72 - out) * 0.2;
                this.puffs[i * 5 + 4] = Math.random();
            }
        }
    }
}
