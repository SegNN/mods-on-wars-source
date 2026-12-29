package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import com.irondrone.client.particle.FireParticles;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer.FogMode;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.NeoForge;

public final class BlastFlash {
    private static final double REACH = 460.0;
    private static final double HAZE_REACH = 120.0;
    private static final double SEEN = 1600.0;
    private static final float HOLD = 3.0F;
    private static final float FADE = 5.0F;
    private static final int HEARTS = 12;
    private static final int HEART_LIFE = 150;
    private static final List<BlastFlash.Heart> hearts = new ArrayList<>();
    private static float lit;
    private static float haze;
    private static long start = -4611686018427387904L;
    private static long ticks;
    private static float held;
    private static float holding;
    private static final double MOTOR_REACH = 0.7;
    private static boolean unlit;
    private static boolean warm;
    private static final Vec3 WHITE_HOT = Fires.blackbody(3200.0);
    private static final Vec3 GOING = Fires.blackbody(1500.0);

    private BlastFlash() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            ticks++;
            held = holding;
            holding = 0.0F;
            hearts.removeIf(h -> ticks - h.start() > 150L);
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) {
                hearts.clear();
            } else if (!mc.isPaused()) {
                hearts.forEach(BlastFlash::smoulder);
            }
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor event) -> {
            float partial = (float)event.getPartialTick();
            float k = haze * hazed(age(partial)) * 0.35F * (BlastLight.working() ? 0.4F : 1.0F);
            if (k > 0.002F) {
                event.setRed(Mth.lerp(k, event.getRed(), 1.0F));
                event.setGreen(Mth.lerp(k, event.getGreen(), 0.72F));
                event.setBlue(Mth.lerp(k, event.getBlue(), 0.38F));
            }

            float w = warmth(partial) * 0.85F * (0.35F + 0.65F * SkyGlow.night(partial)) * (BlastLight.working() ? 0.15F : 1.0F);
            if (w > 0.002F) {
                Vec3 c = warmColour(age(partial));
                event.setRed(Mth.lerp(w, event.getRed(), (float)c.x));
                event.setGreen(Mth.lerp(w, event.getGreen(), (float)c.y));
                event.setBlue(Mth.lerp(w, event.getBlue(), (float)c.z));
            }
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.RenderFog event) -> {
            float k = haze * hazed(age((float)event.getPartialTick()));
            if (k > 0.01F && event.getMode() == FogMode.FOG_TERRAIN) {
                event.setFarPlaneDistance(event.getFarPlaneDistance() * (1.0F - 0.2F * k));
                event.setCanceled(true);
            }
        });
    }

    public static void blast(Vec3 c, float power) {
        DroneWrecks.blast(c, power);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.gameRenderer != null) {
            BlastLight.blast(c, power);
            Camera camera = mc.gameRenderer.getMainCamera();
            Vec3 eye = camera.getPosition();
            Vec3 to = c.subtract(eye);
            double d = to.length();
            float s = (float)Math.sqrt(Mth.clamp(power / 6.0F, 0.3F, 2.0F));
            float near = (float)Mth.clamp(1.0 - d / (460.0 * s), 0.0, 1.0);
            if (!(d > 1600.0 * s)) {
                HitResult hit = mc.level.clip(new ClipContext(eye, c, Block.COLLIDER, Fluid.NONE, CollisionContext.empty()));
                boolean seen = hit.getType() == Type.MISS || hit.getLocation().distanceToSqr(c) < 9.0;
                float light = Math.min(1.0F, 1.15F * near * (seen ? 1.0F : 0.7F));
                if (light > 0.0F && light > lit * flash(age(0.0F))) {
                    lit = light;
                    warm = true;
                    haze = (float)ClientSounds.smooth(120.0 * s - d, 0.0, 120.0 * s * 0.5) * (0.3F + 0.7F * SkyGlow.night(1.0F));
                    start = ticks;
                }
            }
        }
    }

    public static void skyFlash(float light) {
        if (light > 0.01F && light > lit * flash(age(0.0F))) {
            lit = Math.min(1.0F, light);
            warm = false;
            haze = 0.0F;
            start = ticks;
        }
    }

    static void heart(Vec3 at, double k) {
        if (hearts.size() >= 12) {
            hearts.remove(0);
        }

        hearts.add(new BlastFlash.Heart(at, (float)k, ticks));
        BlastLight.ember(at, k);
    }

    private static void smoulder(BlastFlash.Heart h) {
        float t = (float)(ticks - h.start());
        float k = heartCurve(t);
        Minecraft mc = Minecraft.getInstance();
        if (!(k < 0.03F) && mc.gameRenderer != null && !(mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(h.at()) > 2560000.0)) {
            RandomSource r = mc.level.random;
            double spread = 0.6 + 0.7 * h.size();

            for (float n = 1.6F * k * Math.min(2.0F, h.size()); n > 0.0F && (!(n < 1.0F) || !(r.nextFloat() >= n)); n--) {
                Vec3 foot = h.at().add(r.nextGaussian() * spread * 0.5, -0.6 * h.size(), r.nextGaussian() * spread * 0.5);
                FireParticles.tongue(
                    foot.x, foot.y, foot.z, (0.8F + 1.4F * h.size()) * (0.35F + 0.65F * k) * (0.7F + 0.5F * r.nextFloat()), 10 + r.nextInt(8), k
                );
            }
        }
    }

    private static float warmth(float partial) {
        return warm ? lit * flash(age(partial)) : 0.0F;
    }

    private static Vec3 warmColour(float t) {
        return WHITE_HOT.lerp(GOING, Mth.clamp((t - 2.0F) / 14.0F, 0.0F, 1.0F));
    }

    public static void lightmap(NativeImage map, float partial) {
        float k = warmth(partial);
        if (!(k < 0.01F)) {
            k *= 0.4F + 0.6F * SkyGlow.night(partial);
            if (BlastLight.working()) {
                k *= 0.35F;
            }

            Vec3 w = warmColour(age(partial));
            float wr = (float)w.x;
            float wg = (float)w.y;
            float wb = (float)w.z;

            for (int sky = 0; sky < 16; sky++) {
                float s = k * (0.3F + 0.7F * sky / 15.0F);

                for (int block = 0; block < 16; block++) {
                    int abgr = map.getPixelRGBA(block, sky);
                    int r = Math.round(Mth.lerp(s, (abgr & 0xFF) / 255.0F, wr) * 255.0F);
                    int g = Math.round(Mth.lerp(s, (abgr >> 8 & 0xFF) / 255.0F, wg) * 255.0F);
                    int b = Math.round(Mth.lerp(s, (abgr >> 16 & 0xFF) / 255.0F, wb) * 255.0F);
                    map.setPixelRGBA(block, sky, 0xFF000000 | Mth.clamp(b, 0, 255) << 16 | Mth.clamp(g, 0, 255) << 8 | Mth.clamp(r, 0, 255));
                }
            }
        }
    }

    public static Vec3 sky(Vec3 colour, float partial) {
        float k = warmth(partial);
        if (k < 0.01F) {
            return colour;
        } else {
            k *= 0.9F * (0.35F + 0.65F * SkyGlow.night(partial));
            if (BlastLight.working()) {
                k *= 0.12F;
            }

            return colour.lerp(warmColour(age(partial)).scale(0.95), k);
        }
    }

    public static void motor(Vec3 c, float power, float strength) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.gameRenderer != null) {
            Camera camera = mc.gameRenderer.getMainCamera();
            Vec3 eye = camera.getPosition();
            Vec3 to = c.subtract(eye);
            double d = to.length();
            float s = (float)Math.sqrt(Mth.clamp(power / 6.0F, 0.3F, 2.0F));
            float near = (float)Mth.clamp(1.0 - d / (322.0 * s), 0.0, 1.0);
            if (!(d > 1600.0 * s)) {
                HitResult hit = mc.level.clip(new ClipContext(eye, c, Block.COLLIDER, Fluid.NONE, CollisionContext.empty()));
                boolean seen = hit.getType() == Type.MISS || hit.getLocation().distanceToSqr(c) < 9.0;
                holding = Math.max(holding, strength * 0.45F * near * (seen ? 1.0F : 0.6F) * (0.94F + 0.06F * Mth.sin((float)ticks * 0.7F)));
            }
        }
    }

    public static float skyLight(float sky) {
        if (unlit) {
            return sky;
        } else {
            float k = Math.max(lit * flash(age(0.0F)), held);
            return k < 0.01F ? sky : sky + (1.0F - sky) * k;
        }
    }

    static float unlit(ClientLevel level, float partial) {
        unlit = true;

        float var2;
        try {
            var2 = level.getSkyDarken(partial);
        } finally {
            unlit = false;
        }

        return var2;
    }

    private static float age(float partial) {
        return (float)(ticks - start) + partial;
    }

    private static float flash(float t) {
        if (t < 0.0F) {
            return 0.0F;
        } else if (t < 3.0F) {
            return 1.0F;
        } else {
            return warm ? 0.45F * (float)Math.exp(-(t - 3.0F) / 3.0F) + 0.55F * (float)Math.exp(-(t - 3.0F) / 15.0F) : (float)Math.exp(-(t - 3.0F) / 5.0F);
        }
    }

    private static float heartCurve(float t) {
        return t < 0.0F
            ? 0.0F
            : Math.min(1.0F, (t + 0.5F) / 2.0F)
                * (0.45F * (float)Math.exp(-t / 25.0F) + 0.55F * (float)Math.exp(-t / 70.0F))
                * Mth.clamp((150.0F - t) / 30.0F, 0.0F, 1.0F);
    }

    private static float hazed(float t) {
        return t < 0.0F ? 0.0F : Mth.clamp(t / 2.0F, 0.0F, 1.0F) * (float)Math.exp(-t / 14.0F);
    }

    private record Heart(Vec3 at, float size, long start) {
    }
}
