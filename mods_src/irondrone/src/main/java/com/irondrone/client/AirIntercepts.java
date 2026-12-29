package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import com.irondrone.client.light.DynamicLights;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

public final class AirIntercepts {
    private static final double SEEN = 3200.0;
    private static final double MERGED = 90.0;
    private static final double CLOSE = 200.0;
    private static final double SMOKE_SEEN = 1024.0;
    private static final int LIFE = 320;
    private static final int MOST = 16;
    private static final int MERGE_TICKS = 15;
    private static final float[] FIRE = new float[]{1.0F, 0.56F, 0.22F};
    private static final List<AirIntercepts.Burst> bursts = new ArrayList<>();
    private static long ticks;
    private static float blaze;
    private static long blazeStart = -4611686018427387904L;

    private AirIntercepts() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == Stage.AFTER_WEATHER) {
                render(event.getCamera(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
            }
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor event) -> {
            float k = sky((float)event.getPartialTick()) * 0.4F;
            if (k > 0.002F) {
                event.setRed(Mth.lerp(k, event.getRed(), FIRE[0]));
                event.setGreen(Mth.lerp(k, event.getGreen(), FIRE[1]));
                event.setBlue(Mth.lerp(k, event.getBlue(), FIRE[2]));
            }
        });
        WorldLeft.then(bursts::clear);
    }

    public static void burst(Vec3 at, float size) {
        burst(at, size, false);
    }

    public static boolean burst(Vec3 at, float size, boolean sounding) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return false;
        } else {
            double d = ClientSounds.listener().distanceTo(at);

            for (AirIntercepts.Burst b : bursts) {
                if (ticks - b.start <= 15L && b.at.distanceTo(at) < 90.0) {
                    b.size = Math.max(b.size, size) + 0.25F * Math.min(b.size, size);
                    light(b.at, b.size, d);
                    boolean play = sounding && !b.heard;
                    b.heard |= sounding;
                    return play;
                }
            }

            if (d > 3200.0) {
                return sounding;
            } else {
                if (bursts.size() >= 16) {
                    bursts.remove(0);
                }

                RandomSource r = RandomSource.create();
                AirIntercepts.Burst bx = new AirIntercepts.Burst(at, size, ticks, r.nextLong());
                int embers = size < 1.0F ? 0 : Math.round(4.0F + 3.0F * size);

                for (int i = 0; i < embers; i++) {
                    Vec3 dir = new Vec3(r.nextGaussian(), r.nextGaussian() + 0.4, r.nextGaussian());
                    dir = dir.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 1.0, 0.0) : dir.normalize();
                    bx.embers.add(new AirIntercepts.Ember(at, dir.scale((0.4 + 0.8 * r.nextDouble()) * Math.sqrt(size)), 30 + r.nextInt(36)));
                }

                bx.heard = sounding;
                bursts.add(bx);
                light(at, size, d);
                PixelBlasts.intercept(at, size);
                if (d < 1024.0) {
                    PixelBlasts.burstFire(at, size, MunitionEffects.detail(mc.level, d));
                }

                if (d < 200.0) {
                    DynamicLights.flash(at, 15, 12);
                }

                return sounding;
            }
        }
    }

    private static void light(Vec3 at, float size, double d) {
        if (!(size < 0.8F)) {
            float night = SkyGlow.night(1.0F);
            float near = (float)Mth.clamp(1.0 - d / (1400.0F + 900.0F * size), 0.0, 1.0);
            float k = near * Math.min(1.0F, 0.15F + 0.35F * size);
            float now = blaze * blazeCurve((float)(ticks - blazeStart));
            if (k > now) {
                blaze = k;
                blazeStart = ticks;
            }

            BlastFlash.skyFlash(k * 0.8F * (0.3F + 0.7F * night));
            BlastLight.blast(at, size * 2.5F);
        }
    }

    public static float sky(float partial) {
        float k = blaze * blazeCurve((float)(ticks - blazeStart) + partial);
        return k < 0.002F ? 0.0F : k * (0.25F + 0.75F * SkyGlow.night(partial));
    }

    public static Vec3 sky(Vec3 colour, float partial) {
        return burnt(colour, sky(partial) * 0.42F);
    }

    public static Vec3 clouds(Vec3 colour, float partial) {
        return burnt(colour, sky(partial) * 0.85F);
    }

    private static Vec3 burnt(Vec3 colour, float k) {
        return k < 0.002F
            ? colour
            : new Vec3(Math.min(1.0, colour.x + FIRE[0] * k), Math.min(1.0, colour.y + FIRE[1] * k), Math.min(1.0, colour.z + FIRE[2] * k));
    }

    private static float blazeCurve(float t) {
        return t < 0.0F ? 0.0F : Math.min(1.0F, (t + 0.5F) / 2.5F) * (t < 5.0F ? 1.0F : (float)Math.exp(-(t - 5.0F) / 16.0F));
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            bursts.clear();
        } else if (!mc.isPaused()) {
            ticks++;
            bursts.removeIf(bx -> ticks - bx.start > 320L);

            for (AirIntercepts.Burst b : bursts) {
                long age = ticks - b.start;

                for (AirIntercepts.Ember e : b.embers) {
                    e.lx = e.x;
                    e.ly = e.y;
                    e.lz = e.z;
                    if (age <= e.life) {
                        e.vx *= 0.95;
                        e.vy = e.vy * 0.95 - 0.035;
                        e.vz *= 0.95;
                        e.x = e.x + e.vx;
                        e.y = e.y + e.vy;
                        e.z = e.z + e.vz;
                    }
                }
            }
        }
    }

    private static void render(Camera camera, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (!bursts.isEmpty() && mc.level != null && Glows.ready()) {
            Vec3 cam = camera.getPosition();
            Vec3 left = new Vec3(camera.getLeftVector());
            Vec3 up = new Vec3(camera.getUpVector());
            double drawn = mc.gameRenderer.getDepthFar() * 0.6;
            float night = SkyGlow.night(partial);
            float dusk = 0.35F + 0.65F * night;
            float day = 0.3F + 0.7F * night;
            double sight = mc.options.getEffectiveRenderDistance() * 16;
            Matrix4f m = Glows.view(camera);
            BufferSource buffers = mc.renderBuffers().bufferSource();
            VertexConsumer vc = AfterShaders.buffer(buffers, Glows.WORLD);

            for (AirIntercepts.Burst b : bursts) {
                float t = (float)(ticks - b.start) + partial;
                if (!(t > 140.0F)) {
                    Vec3 c = b.at.subtract(cam);
                    double d = c.length();
                    double k = d > drawn ? drawn / d : 1.0;
                    Vec3 p = c.scale(k);
                    Vec3 view = c.scale(1.0 / Math.max(d, 0.001));
                    float flash = flash(t);
                    float fire = fire(t);
                    float cool = Mth.clamp(t / 30.0F, 0.0F, 1.0F);
                    double grown = 0.5 + 0.5 * Math.min(1.0F, t / 6.0F);
                    double s = Math.sqrt(b.size);
                    double r = Math.min(Math.max((5.0F + 4.0F * b.size) * grown, d * 0.026 * s * grown), 1.0 + 0.25 * d) * k;
                    float lit = Math.max(flash, fire * 0.75F);
                    float own = ClientConfig.ownBlasts() ? (float)Mth.clamp((d / sight - 0.7) / 0.25, 0.0, 1.0) : 1.0F;
                    float wash = own + (1.0F - own) * 0.6F * night;
                    if (b.size >= 0.8F) {
                        float burn = blazeCurve(t) * Math.min(1.0F, 0.3F + 0.35F * b.size) * (0.3F + 0.7F * night);
                        double sky = Math.max(r * 16.0, d * 0.7 * k);
                        Glows.oval(vc, m, p, left.scale(sky), up.scale(sky * 0.8), 255, 116, 40, Math.min(1.0F, 0.3F * burn * wash));
                        Glows.oval(vc, m, p, left.scale(r * 6.0), up.scale(r * 5.4), 255, 132, 46, Math.min(1.0F, 0.42F * lit * dusk * wash));
                    }

                    if (!(own <= 0.0F)) {
                        Glows.oval(vc, m, p, left.scale(r * 2.8), up.scale(r * 2.6), 255, 176, 84, Math.min(1.0F, 0.55F * lit * day * own));
                        Glows.oval(vc, m, p, left.scale(r * 2.0), up.scale(r * 2.0), 255, 246, 226, Math.min(1.0F, flash * day * own));
                        double swell = 1.0 + 0.45 * Math.min(1.0F, t / 30.0F);
                        float breathe = 0.94F + 0.06F * Mth.sin(t * 0.9F + (float)(b.salt & 15L));
                        Vec3 risen = p.add(up.scale(r * 0.25 * Math.min(1.0F, t / 40.0F)));
                        Glows.oval(
                            vc,
                            m,
                            risen,
                            left.scale(r * 1.45 * swell * breathe),
                            up.scale(r * 1.55 * swell * breathe),
                            255,
                            mix(200, 84, cool),
                            mix(110, 24, cool),
                            Math.min(1.0F, 0.75F * fire * day * own)
                        );
                        Glows.oval(
                            vc,
                            m,
                            risen,
                            left.scale(r * swell),
                            up.scale(r * 1.05 * swell),
                            255,
                            mix(236, 120, cool),
                            mix(170, 38, cool),
                            Math.min(1.0F, fire * day * own)
                        );
                        Glows.oval(
                            vc, m, risen, left.scale(r * 0.5), up.scale(r * 0.5), 255, 250, 238, Math.min(1.0F, fire * day * own * (float)Math.exp(-t / 9.0F))
                        );

                        for (AirIntercepts.Ember e : b.embers) {
                            if (!(t > e.life)) {
                                float life = t / e.life;
                                float a = (1.0F - life * life) * Math.min(1.0F, t / 3.0F) * 0.8F * own;
                                Vec3 at = new Vec3(Mth.lerp(partial, e.lx, e.x), Mth.lerp(partial, e.ly, e.y), Mth.lerp(partial, e.lz, e.z)).subtract(cam);
                                double de = at.length();
                                double ke = de > drawn ? drawn / de : 1.0;
                                double es = Math.max(0.3 * s, de * 0.0022) * ke;
                                int g = mix(220, 100, life);
                                int bl = mix(140, 26, life);
                                Glows.oval(vc, m, at.scale(ke), left.scale(es * 0.7), up.scale(es * 0.7), 255, g, bl, a * 0.8F);
                            }
                        }
                    }
                }
            }

            AfterShaders.endBatch(buffers, Glows.WORLD);
        }
    }

    private static float flash(float t) {
        return t < 0.0F ? 0.0F : (t < 2.5F ? Math.min(1.0F, (t + 0.5F) / 1.5F) : (float)Math.exp(-(t - 2.5F) / 3.0F));
    }

    private static float fire(float t) {
        return t < 0.0F ? 0.0F : Math.min(1.0F, (t + 0.3F) / 2.0F) * (t < 6.0F ? 1.0F : (float)Math.exp(-(t - 6.0F) / 18.0F));
    }

    private static int mix(int from, int to, double y) {
        return (int)Math.round(from + (to - from) * Mth.clamp(y, 0.0, 1.0));
    }

    private static final class Burst {
        final Vec3 at;
        float size;
        final long start;
        final long salt;
        final List<AirIntercepts.Ember> embers = new ArrayList<>();
        boolean heard;

        Burst(Vec3 at, float size, long start, long salt) {
            this.at = at;
            this.size = size;
            this.start = start;
            this.salt = salt;
        }
    }

    private static final class Ember {
        double x;
        double y;
        double z;
        double vx;
        double vy;
        double vz;
        double lx;
        double ly;
        double lz;
        final int life;

        Ember(Vec3 at, Vec3 v, int life) {
            this.x = this.lx = at.x;
            this.y = this.ly = at.y;
            this.z = this.lz = at.z;
            this.vx = v.x;
            this.vy = v.y;
            this.vz = v.z;
            this.life = life;
        }
    }
}
