package com.irondrone.client.particle;


import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import com.irondrone.client.ClientSounds;
import com.irondrone.client.Fires;
import com.irondrone.client.Smokes;
import com.irondrone.client.Wind;
import com.irondrone.registry.ModParticles;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class ModParticleProviders {
    private static final int FULL_BRIGHT = 15728880;
    private static final int VARIANTS = 8;
    private static final int FRAMES = 8;
    private static int clock;
    private static boolean smokeHandedIn;

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isPaused() && mc.level != null && mc.level.tickRateManager().runsNormally()) {
            clock++;
        }
    }

    private static void particlesDone() {
        FireParticles.done();
    }

    private ModParticleProviders() {
    }

    public static void delay(@Nullable Particle particle, int ticks) {
        if (particle instanceof ModParticleProviders.Smoke smoke) {
            smoke.hold(ticks);
        } else if (particle instanceof FireParticles.Billow billow) {
            billow.hold(ticks);
        }
    }

    private static TextureAtlasSprite frame(SpriteSet sprites, int variant, int frame) {
        return sprites.get(variant * 8 + Mth.clamp(frame, 0, 7), 63);
    }

    public static void register(RegisterParticleProvidersEvent event) {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (RenderLevelStageEvent e) -> {
            if (e.getStage() == Stage.AFTER_PARTICLES) {
                particlesDone();
            }
        });
        event.registerSpriteSet(
            (ParticleType)ModParticles.EMBER.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Ember(level, x, y, z, dx, dy, dz, sprites)
        );
        FireParticles.register(event);
        PixelParticle.register(event);
        if (!smokeHandedIn) {
            smokeHandedIn = true;
            Smokes.add((vc, m, camera, partialTick, far) -> {
                if (!far) {
                    ModParticleProviders.Smoke.drawAll(vc, m, camera, partialTick);
                }
            });
        }

        event.registerSpriteSet(
            (ParticleType)ModParticles.DEBRIS_SMOKE.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Smoke(
                level, x, y, z, dx, dy, dz, sprites, ModParticleProviders.Smoke.Kind.WISP
            )
        );
        event.registerSpriteSet(
            (ParticleType)ModParticles.DARK_SMOKE.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Smoke(
                level, x, y, z, dx, dy, dz, sprites, ModParticleProviders.Smoke.Kind.DARK
            )
        );
        event.registerSpriteSet(
            (ParticleType)ModParticles.FIRE_SMOKE.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Smoke(
                level, x, y, z, dx, dy, dz, sprites, ModParticleProviders.Smoke.Kind.FIRE
            )
        );
        event.registerSpriteSet(
            (ParticleType)ModParticles.BLAST_CLOUD.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Smoke(
                level, x, y, z, dx, dy, dz, sprites, ModParticleProviders.Smoke.Kind.BLAST
            )
        );
        event.registerSpriteSet(
            (ParticleType)ModParticles.WHITE_SMOKE.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Smoke(
                level, x, y, z, dx, dy, dz, sprites, ModParticleProviders.Smoke.Kind.TRAIL
            )
        );
        event.registerSpriteSet(
            (ParticleType)ModParticles.LAUNCH_CLOUD.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Smoke(
                level, x, y, z, dx, dy, dz, sprites, ModParticleProviders.Smoke.Kind.LAUNCH
            )
        );
        event.registerSpriteSet(
            (ParticleType)ModParticles.ROCKET_TRAIL.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Smoke(
                level, x, y, z, dx, dy, dz, sprites, ModParticleProviders.Smoke.Kind.ROCKET
            )
        );
        event.registerSpriteSet(
            (ParticleType)ModParticles.SPARK.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Spark(level, x, y, z, dx, dy, dz, sprites, false)
        );
        event.registerSpriteSet(
            (ParticleType)ModParticles.IMPACT_SPARK.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Spark(level, x, y, z, dx, dy, dz, sprites, true)
        );
        event.registerSpriteSet(
            (ParticleType)ModParticles.COOK_SPARK.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Streak(level, x, y, z, dx, dy, dz, sprites, false)
        );
        event.registerSpriteSet(
            (ParticleType)ModParticles.COOK_EMBER.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Streak(level, x, y, z, dx, dy, dz, sprites, true)
        );
        event.registerSpriteSet(
            (ParticleType)ModParticles.COOK_ROUND.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Round(level, x, y, z, dx, dy, dz, sprites)
        );
        event.registerSpriteSet(
            (ParticleType)ModParticles.COOK_CLOUD.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Smoke(
                level, x, y, z, dx, dy, dz, sprites, ModParticleProviders.Smoke.Kind.PLUME
            )
        );
        event.registerSpriteSet(
            (ParticleType)ModParticles.FLASH.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Flash(level, x, y, z, sprites, (float)dx)
        );
        event.registerSpriteSet(
            (ParticleType)ModParticles.IMPACT_FLASH.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Burst(level, x, y, z, sprites, (float)dx, (int)dy)
        );
        event.registerSpriteSet(
            (ParticleType)ModParticles.MISSILE_SMOKE.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Smoke(
                level, x, y, z, dx, dy, dz, sprites, ModParticleProviders.Smoke.Kind.MISSILE
            )
        );
        event.registerSpriteSet(
            (ParticleType)ModParticles.EXHAUST.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Smoke(
                level, x, y, z, dx, dy, dz, sprites, ModParticleProviders.Smoke.Kind.EXHAUST
            )
        );
        event.registerSpriteSet(
            (ParticleType)ModParticles.GUN_SMOKE.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Smoke(
                level, x, y, z, dx, dy, dz, sprites, ModParticleProviders.Smoke.Kind.GUN
            )
        );
        event.registerSpriteSet(
            (ParticleType)ModParticles.GUN_HAZE.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Smoke(
                level, x, y, z, dx, dy, dz, sprites, ModParticleProviders.Smoke.Kind.HAZE
            )
        );
        event.registerSpriteSet(
            (ParticleType)ModParticles.IMPACT_SMOKE.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Smoke(
                level, x, y, z, dx, dy, dz, sprites, ModParticleProviders.Smoke.Kind.IMPACT
            )
        );
        event.registerSpriteSet(
            (ParticleType)ModParticles.FLAK_SMOKE.get(),
            sprites -> (o, level, x, y, z, dx, dy, dz) -> new ModParticleProviders.Smoke(
                level, x, y, z, dx, dy, dz, sprites, ModParticleProviders.Smoke.Kind.FLAK
            )
        );
        event.registerSpriteSet(ModParticles.IMPACT_DUST.get(), sprites -> (o, level, x, y, z, dx, dy, dz) -> {
            ModParticleProviders.Smoke dust = new ModParticleProviders.Smoke(level, x, y, z, dx, dy, dz, sprites, ModParticleProviders.Smoke.Kind.IMPACT_DUST);
            float shade = 0.92F + level.random.nextFloat() * 0.12F;
            dust.setColor(o.getRed() * shade, o.getGreen() * shade, o.getBlue() * shade);
            return dust;
        });
        event.registerSpriteSet(ModParticles.DUST.get(), sprites -> (o, level, x, y, z, dx, dy, dz) -> {
            ModParticleProviders.Smoke dust = new ModParticleProviders.Smoke(level, x, y, z, dx, dy, dz, sprites, ModParticleProviders.Smoke.Kind.DUST);
            float shade = 0.9F + level.random.nextFloat() * 0.15F;
            dust.setColor(o.getRed() * shade, o.getGreen() * shade, o.getBlue() * shade);
            return dust;
        });
    }

    private static float played(int age, int lifetime, float partialTick) {
        return Mth.clamp((age + partialTick) / lifetime, 0.0F, 0.999F);
    }

    static class Burst extends TextureSheetParticle {
        private static final int FRAMES = 6;
        private final SpriteSet sprites;
        private final float size;

        Burst(ClientLevel level, double x, double y, double z, SpriteSet sprites, float size, int ticks) {
            super(level, x, y, z);
            this.sprites = sprites;
            this.lifetime = ticks > 0 ? ticks : 4;
            this.hasPhysics = false;
            this.gravity = 0.0F;
            this.size = size <= 0.0F ? 1.0F : size;
            this.quadSize = this.size * 0.7F;
            this.roll = this.oRoll = this.random.nextInt(4) * (float) (Math.PI / 2);
            this.setSprite(sprites.get(0, 5));
        }

        public void render(VertexConsumer buffer, Camera camera, float partialTick) {
            float t = ModParticleProviders.played(this.age, this.lifetime, partialTick);
            this.setSprite(this.sprites.get((int)(t * 6.0F), 5));
            this.quadSize = this.size * (0.7F + 0.45F * (1.0F - (1.0F - t) * (1.0F - t)));
            super.render(buffer, camera, partialTick);
        }

        public int getLightColor(float partialTick) {
            return 15728880;
        }

        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }

    static class Ember extends TextureSheetParticle {
        private final float size;
        private final float seed = (float)Math.random();

        Ember(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites) {
            super(level, x, y, z, dx, dy, dz);
            this.xd = dx;
            this.yd = dy;
            this.zd = dz;
            this.hasPhysics = false;
            this.lifetime = 26 + this.random.nextInt(50);
            this.gravity = 0.02F + this.random.nextFloat() * 0.07F;
            this.friction = 0.88F + this.random.nextFloat() * 0.05F;
            this.size = 0.04F + this.random.nextFloat() * 0.05F;
            this.quadSize = this.size;
            this.setColor(1.0F, 0.96F, 0.7F);
            this.pickSprite(sprites);
        }

        public void tick() {
            super.tick();
            float life = (float)this.age / this.lifetime;
            this.setColor(1.0F, 0.96F - 0.62F * life, Math.max(0.05F, 0.7F - 1.1F * life));
            this.quadSize = this.size * (life > 0.6F ? 1.0F - (life - 0.6F) / 0.4F * 0.7F : 1.0F) * (0.75F + 0.5F * this.random.nextFloat());
            this.xd = this.xd + Wind.x * 0.6;
            this.zd = this.zd + Wind.z * 0.6;
        }

        public int getLightColor(float partialTick) {
            return 15728880;
        }

        public void render(VertexConsumer buffer, Camera camera, float partialTick) {
            if (!Fires.ready()) {
                super.render(buffer, camera, partialTick);
            } else {
                Vec3 eye = camera.getPosition();
                float life = Mth.clamp((this.age + partialTick) / this.lifetime, 0.0F, 1.0F);
                FireParticles.ember(
                    FireParticles.out(buffer),
                    camera,
                    Mth.lerp(partialTick, this.xo, this.x) - eye.x,
                    Mth.lerp(partialTick, this.yo, this.y) - eye.y,
                    Mth.lerp(partialTick, this.zo, this.z) - eye.z,
                    this.xd,
                    this.yd,
                    this.zd,
                    this.size * 2.2F,
                    this.seed,
                    0.15F + 0.75F * life,
                    life > 0.7F ? 1.0F - (life - 0.7F) / 0.3F : 1.0F
                );
            }
        }

        public ParticleRenderType getRenderType() {
            return Fires.ready() ? FireParticles.FIRE : ParticleRenderType.PARTICLE_SHEET_OPAQUE;
        }
    }

    static class Flash extends TextureSheetParticle {
        private final float seed = (float)Math.random();

        Flash(ClientLevel level, double x, double y, double z, SpriteSet sprites, float size) {
            super(level, x, y, z);
            this.lifetime = 4;
            this.hasPhysics = false;
            this.gravity = 0.0F;
            this.quadSize = size <= 0.0F ? 2.0F : size;
            this.pickSprite(sprites);
        }

        public void render(VertexConsumer buffer, Camera camera, float partialTick) {
            if (Fires.ready()) {
                Vec3 eye = camera.getPosition();
                Vec3 c = new Vec3(
                    Mth.lerp(partialTick, this.xo, this.x) - eye.x,
                    Mth.lerp(partialTick, this.yo, this.y) - eye.y,
                    Mth.lerp(partialTick, this.zo, this.z) - eye.z
                );
                float t = this.age + partialTick;
                float life = Mth.clamp(t / this.lifetime, 0.0F, 1.0F);
                float k = Math.min(1.0F, (t + 0.3F) / 0.9F) * (1.0F - life * life);
                float r = this.quadSize * (1.5F + 0.5F * life);
                Fires.draw(
                    FireParticles.out(buffer),
                    null,
                    c,
                    new Vec3(camera.getLeftVector()).scale(r),
                    new Vec3(camera.getUpVector()).scale(r),
                    2,
                    this.seed,
                    life,
                    k,
                    0.0F
                );
            }
        }

        public AABB getRenderBoundingBox(float partialTicks) {
            return this.getBoundingBox().inflate(this.quadSize * 2.0F + 0.5);
        }

        public ParticleRenderType getRenderType() {
            return Fires.ready() ? FireParticles.FIRE : ParticleRenderType.NO_RENDER;
        }
    }

    static class Round extends TextureSheetParticle {
        private final float size;

        Round(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites) {
            super(level, x, y, z, dx, dy, dz);
            this.xd = dx;
            this.yd = dy;
            this.zd = dz;
            this.lifetime = 50 + this.random.nextInt(50);
            this.gravity = 0.3F;
            this.friction = 0.99F;
            this.size = 0.2F + this.random.nextFloat() * 0.12F;
            this.quadSize = this.size;
            this.pickSprite(sprites);
        }

        public void tick() {
            if (!this.onGround && this.age < this.lifetime - 1) {
                super.tick();
                this.quadSize = this.size * (0.85F + 0.3F * this.random.nextFloat());
                this.level
                    .addParticle(
                        (ParticleOptions)ModParticles.COOK_EMBER.get(),
                        this.x,
                        this.y,
                        this.z,
                        this.xd * 0.15 + this.random.nextGaussian() * 0.01,
                        this.yd * 0.15,
                        this.zd * 0.15 + this.random.nextGaussian() * 0.01
                    );
                if (this.age % 3 == 0) {
                    this.level.addParticle((ParticleOptions)ModParticles.EXHAUST.get(), this.x, this.y, this.z, 0.0, 0.01, 0.0);
                }
            } else {
                this.level.addParticle((ParticleOptions)ModParticles.IMPACT_FLASH.get(), this.x, this.y + 0.2, this.z, 0.9, 4.0, 0.0);
                ClientSounds.impact(this.x, this.y, this.z, 0.5F, false, true, null);

                for (int i = 0; i < 6; i++) {
                    this.level
                        .addParticle(
                            (ParticleOptions)ModParticles.COOK_EMBER.get(),
                            this.x,
                            this.y + 0.2,
                            this.z,
                            this.random.nextGaussian() * 0.15,
                            0.1 + this.random.nextDouble() * 0.15,
                            this.random.nextGaussian() * 0.15
                        );
                }

                this.remove();
            }
        }

        public int getLightColor(float partialTick) {
            return 15728880;
        }

        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }

    static class Smoke extends TextureSheetParticle {
        private static final float[] LIT = new float[]{0.72F, 0.46F, 0.3F};
        private static final float[] SOOT = new float[]{0.24F, 0.22F, 0.22F};
        private static final float[] BLAZE = new float[]{1.0F, 0.7F, 0.46F};
        private static final float[] PALE = new float[]{0.47F, 0.45F, 0.44F};
        private static final float[] TAN = new float[]{0.86F, 0.74F, 0.6F};
        private static final float[] ASH = new float[]{0.6F, 0.58F, 0.57F};
        private static final float[] EMBER = new float[]{1.0F, 0.42F, 0.2F};
        private static final float[] DUSK = new float[]{0.56F, 0.47F, 0.47F};
        private static final float[] SCRAP = new float[]{1.0F, 0.58F, 0.26F};
        private static final float[] MOTOR = new float[]{1.0F, 0.82F, 0.6F};
        private static final int PUFFS = 6;
        private static final int PUFF_FRAMES = 12;
        private final SpriteSet sprites;
        private final ModParticleProviders.Smoke.Kind kind;
        private float startSize;
        private final float growth;
        private final float fadeFrom;
        private final float shade;
        private final float startAlpha;
        private final int variant;
        private final boolean mirrored;
        private int held;
        private int appear = 6;
        private static final int APPEAR = 6;
        private final float seed;
        private static final List<ModParticleProviders.Smoke> LIVE = new ArrayList<>();
        private int ticked;
        private int lightKept;
        private int lightFor = -1;
        private int moves;
        private static final float[] SHONE = new float[3];
        private static final double NEAR_CLEAR = 1.5;

        Smoke(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites, ModParticleProviders.Smoke.Kind kind) {
            super(level, x, y, z, dx, dy, dz);
            this.sprites = sprites;
            this.kind = kind;
            this.xd = dx;
            this.yd = dy;
            this.zd = dz;
            this.hasPhysics = false;

            this.shade = switch (kind) {
                case DARK -> 0.2F + this.random.nextFloat() * 0.15F;
                case FIRE, BLAST, PLUME -> 0.84F + this.random.nextFloat() * 0.16F;
                case TRAIL, MISSILE -> 0.9F + this.random.nextFloat() * 0.1F;
                case EXHAUST -> 0.38F + this.random.nextFloat() * 0.12F;
                case GUN -> 0.92F + this.random.nextFloat() * 0.1F;
                case DUST, IMPACT_DUST -> 1.0F;
                case HAZE -> 0.82F + this.random.nextFloat() * 0.08F;
                case IMPACT -> 0.2F + this.random.nextFloat() * 0.12F;
                case LAUNCH -> 0.84F + this.random.nextFloat() * 0.14F;
                case ROCKET -> 0.9F + this.random.nextFloat() * 0.1F;
                case FLAK -> 0.06F + this.random.nextFloat() * 0.05F;
                case WISP -> 0.36F + this.random.nextFloat() * 0.14F;
            };
            this.setColor(this.shade, this.shade, this.shade * (kind == ModParticleProviders.Smoke.Kind.DARK ? 0.96F : 1.0F));

            this.lifetime = switch (kind) {
                case DARK, TRAIL -> 90 + this.random.nextInt(70);
                case FIRE -> 180 + this.random.nextInt(100);
                case BLAST -> 170 + this.random.nextInt(80);
                case MISSILE -> 140 + this.random.nextInt(80);
                case EXHAUST -> 14 + this.random.nextInt(10);
                case GUN -> 18 + this.random.nextInt(12);
                case DUST -> 40 + this.random.nextInt(40);
                case HAZE -> 140 + this.random.nextInt(80);
                case IMPACT -> 60 + this.random.nextInt(40);
                case IMPACT_DUST -> 60 + this.random.nextInt(40);
                case PLUME -> 260 + this.random.nextInt(120);
                case LAUNCH -> 90 + this.random.nextInt(60);
                case ROCKET -> 110 + this.random.nextInt(70);
                case FLAK -> 80 + this.random.nextInt(40);
                case WISP -> 30 + this.random.nextInt(34);
            };

            this.startSize = switch (kind) {
                case DARK -> 0.45F + this.random.nextFloat() * 0.4F;
                case FIRE -> 0.8F + this.random.nextFloat() * 0.5F;
                case BLAST -> 0.9F + this.random.nextFloat() * 0.5F;
                case TRAIL -> 0.16F + this.random.nextFloat() * 0.05F;
                case MISSILE -> 0.3F + this.random.nextFloat() * 0.12F;
                case EXHAUST -> 0.08F + this.random.nextFloat() * 0.04F;
                case GUN -> 0.22F + this.random.nextFloat() * 0.08F;
                case DUST -> 0.25F + this.random.nextFloat() * 0.15F;
                case HAZE -> 0.7F + this.random.nextFloat() * 0.3F;
                case IMPACT -> 0.4F + this.random.nextFloat() * 0.15F;
                case IMPACT_DUST -> 0.4F + this.random.nextFloat() * 0.2F;
                case PLUME -> 3.2F + this.random.nextFloat() * 1.8F;
                case LAUNCH -> 0.4F + this.random.nextFloat() * 0.25F;
                case ROCKET -> 0.45F + this.random.nextFloat() * 0.15F;
                case FLAK -> 0.55F + this.random.nextFloat() * 0.25F;
                case WISP -> 0.13F + this.random.nextFloat() * 0.1F;
            };

            this.growth = switch (kind) {
                case DARK -> 1.1F;
                case FIRE -> 1.8F;
                case BLAST -> 2.2F;
                case TRAIL -> 1.7F;
                case MISSILE -> 2.6F;
                case EXHAUST -> 1.4F;
                case GUN -> 1.3F;
                case DUST -> 1.8F;
                case HAZE -> 1.4F;
                case IMPACT -> 1.6F;
                case IMPACT_DUST -> 1.8F;
                case PLUME -> 1.8F;
                case LAUNCH -> 1.8F;
                case ROCKET -> 2.6F;
                case FLAK -> 1.5F;
                case WISP -> 2.4F;
            };

            this.friction = switch (kind) {
                case DARK, FIRE -> 0.94F;
                case BLAST -> 0.9F;
                case TRAIL, MISSILE, DUST -> 0.9F;
                case EXHAUST -> 0.88F;
                case GUN -> 0.84F;
                case HAZE -> 0.92F;
                case IMPACT -> 0.86F;
                case IMPACT_DUST -> 0.84F;
                case PLUME -> 0.96F;
                case LAUNCH, ROCKET -> 0.9F;
                case FLAK -> 0.86F;
                case WISP -> 0.88F;
            };

            this.gravity = switch (kind) {
                case DARK -> -0.04F;
                case FIRE -> -0.05F;
                case BLAST -> -0.025F;
                case TRAIL, MISSILE -> -0.006F;
                case EXHAUST -> -0.03F;
                case GUN -> -0.006F;
                case DUST -> 0.004F;
                case HAZE -> -0.004F;
                case IMPACT -> -0.012F;
                case IMPACT_DUST -> 0.003F;
                case PLUME -> -0.03F;
                case LAUNCH -> -0.003F;
                case ROCKET -> -0.002F;
                case FLAK -> -0.003F;
                case WISP -> -0.008F;
            };

            this.fadeFrom = switch (kind) {
                case DARK, FIRE, BLAST, PLUME -> 0.85F;
                case TRAIL -> 0.8F;
                case MISSILE -> 0.45F;
                case EXHAUST -> 0.6F;
                case GUN, HAZE, IMPACT, IMPACT_DUST, FLAK -> 0.0F;
                case DUST -> 0.7F;
                case LAUNCH -> 0.3F;
                case ROCKET -> 0.35F;
                case WISP -> 0.7F;
            };

            this.startAlpha = switch (kind) {
                case GUN -> 0.6F;
                default -> 1.0F;
                case HAZE -> 0.3F;
                case IMPACT -> 0.85F;
                case IMPACT_DUST -> 0.82F;
                case LAUNCH -> 0.72F;
                case ROCKET -> 0.78F;
                case FLAK -> 0.95F;
            };
            this.quadSize = this.startSize;
            this.variant = kind.billow() ? this.random.nextInt(8) : this.random.nextInt(6);
            this.mirrored = kind.billow() && this.random.nextBoolean();
            this.roll = this.oRoll = !kind.motor() && !kind.billow() ? this.random.nextInt(4) * (float) (Math.PI / 2) : 0.0F;
            this.alpha = this.startAlpha;
            this.seed = this.random.nextFloat();
            this.frame();
            this.ticked = ModParticleProviders.clock;
            LIVE.add(this);
        }

        static void drawAll(VertexConsumer vc, Matrix4f m, Camera camera, float partialTick) {
            ClientLevel now = Minecraft.getInstance().level;
            if (now != null && !LIVE.isEmpty()) {
                Smokes.Frame frame = Smokes.frame(m, camera, now, partialTick);
                Iterator<ModParticleProviders.Smoke> it = LIVE.iterator();

                while (it.hasNext()) {
                    ModParticleProviders.Smoke s = it.next();
                    if (s.isAlive() && s.level == now && ModParticleProviders.clock - s.ticked <= 4) {
                        s.draw(vc, frame, partialTick);
                    } else {
                        it.remove();
                    }
                }
            } else {
                LIVE.clear();
            }
        }

        private void draw(VertexConsumer vc, Smokes.Frame frame, float partialTick) {
            if (this.held <= 0 && !(this.alpha <= 0.01F)) {
                double cx = Mth.lerp(partialTick, this.xo, this.x) - frame.camX;
                double cy = Mth.lerp(partialTick, this.yo, this.y) - frame.camY;
                double cz = Mth.lerp(partialTick, this.zo, this.z) - frame.camZ;
                double size = this.getQuadSize(partialTick);
                if (!frame.unseen(cx, cy, cz, size)) {
                    if (this.kind == ModParticleProviders.Smoke.Kind.FLAK) {
                        double d = Math.sqrt(cx * cx + cy * cy + cz * cz);
                        double clear = Math.max(16.0, RenderSystem.getShaderFogStart() * 0.8);
                        if (d > clear) {
                            cx *= clear / d;
                            cy *= clear / d;
                            cz *= clear / d;
                            size *= clear / d;
                        }
                    }

                    if (this.kind != ModParticleProviders.Smoke.Kind.GUN && this.kind != ModParticleProviders.Smoke.Kind.HAZE
                        || !(Math.sqrt(cx * cx + cy * cy + cz * cz) < size * 0.5 + 1.5)) {
                        if (this.lightFor != this.moves) {
                            this.lightFor = this.moves;
                            this.lightKept = this.getLightColor(partialTick);
                        }

                        frame.light(this.lightKept, SHONE);
                        frame.puff(vc, cx, cy, cz, size, this.seed, this.rCol * SHONE[0], this.gCol * SHONE[1], this.bCol * SHONE[2], this.alpha);
                    }
                }
            }
        }

        private float nearFade(Vec3 c, double size) {
            return (this.kind == ModParticleProviders.Smoke.Kind.GUN || this.kind == ModParticleProviders.Smoke.Kind.HAZE) && c.length() < size * 0.5 + 1.5
                ? 0.0F
                : 1.0F;
        }

        void hold(int ticks) {
            this.held = ticks;
            this.appear = 0;
            this.alpha = 0.0F;
        }

        public Particle scale(float k) {
            this.startSize *= k;
            this.quadSize = this.startSize;
            return this;
        }

        public void setColor(float red, float green, float blue) {
            super.setColor(Math.min(1.0F, red), Math.min(1.0F, green), Math.min(1.0F, blue));
        }

        protected float getU0() {
            return this.mirrored ? super.getU1() : super.getU0();
        }

        protected float getU1() {
            return this.mirrored ? super.getU0() : super.getU1();
        }

        private void frame() {
            int lead = Math.round(this.lifetime * this.kind.lead());
            if (!this.kind.billow()) {
                int frame = Math.min(11, (this.age + lead) * 12 / (this.lifetime + lead));
                this.setSprite(this.sprites.get(this.variant * 12 + frame, 71));
            } else {
                float life = Mth.clamp((float)this.age / this.lifetime, 0.0F, 1.0F);
                this.setSprite(ModParticleProviders.frame(this.sprites, this.variant, (int)(8.0 * Math.pow(life, 1.5))));
            }
        }

        public void tick() {
            this.ticked = ModParticleProviders.clock;
            this.moves++;
            if (this.held > 0) {
                this.held--;
                this.xo = this.x;
                this.yo = this.y;
                this.zo = this.z;
            } else {
                super.tick();
                float life = (float)this.age / this.lifetime;
                this.quadSize = this.startSize * (1.0F + this.growth * (1.0F - (1.0F - life) * (1.0F - life)));
                if (this.kind.puff()) {
                    this.alpha = this.startAlpha * Mth.clamp((1.0F - life) / 0.7F, 0.0F, 1.0F);
                } else {
                    this.alpha = this.startAlpha * (1.0F - Mth.clamp((life - this.fadeFrom) / (1.0F - this.fadeFrom), 0.0F, 1.0F));
                }

                if (this.appear < 6) {
                    this.alpha = this.alpha * (++this.appear / 6.0F);
                }

                if (this.kind == ModParticleProviders.Smoke.Kind.FIRE) {
                    float k = Mth.clamp(life / 0.4F, 0.0F, 1.0F);
                    this.setColor(
                        this.shade * Mth.lerp(k, LIT[0], SOOT[0]), this.shade * Mth.lerp(k, LIT[1], SOOT[1]), this.shade * Mth.lerp(k, LIT[2], SOOT[2])
                    );
                } else if (this.kind == ModParticleProviders.Smoke.Kind.GUN) {
                    float k = Mth.clamp(life / 0.45F, 0.0F, 1.0F);
                    this.setColor(this.shade * Mth.lerp(k, TAN[0], ASH[0]), this.shade * Mth.lerp(k, TAN[1], ASH[1]), this.shade * Mth.lerp(k, TAN[2], ASH[2]));
                } else if (this.kind == ModParticleProviders.Smoke.Kind.BLAST) {
                    float k = Mth.clamp(life / 0.2F, 0.0F, 1.0F);
                    this.setColor(
                        this.shade * Mth.lerp(k, BLAZE[0], PALE[0]), this.shade * Mth.lerp(k, BLAZE[1], PALE[1]), this.shade * Mth.lerp(k, BLAZE[2], PALE[2])
                    );
                } else if (this.kind == ModParticleProviders.Smoke.Kind.PLUME) {
                    float k = Mth.clamp((life - 0.04F) / 0.3F, 0.0F, 1.0F);
                    this.setColor(
                        this.shade * Mth.lerp(k, EMBER[0], DUSK[0]), this.shade * Mth.lerp(k, EMBER[1], DUSK[1]), this.shade * Mth.lerp(k, EMBER[2], DUSK[2])
                    );
                } else if (this.kind == ModParticleProviders.Smoke.Kind.LAUNCH) {
                    float k = Mth.clamp(life / 0.05F, 0.0F, 1.0F);
                    this.setColor(Mth.lerp(k, MOTOR[0], this.shade), Mth.lerp(k, MOTOR[1], this.shade), Mth.lerp(k, MOTOR[2], this.shade));
                } else if (this.kind == ModParticleProviders.Smoke.Kind.WISP) {
                    float k = Mth.clamp(life / 0.3F, 0.0F, 1.0F);
                    this.setColor(Mth.lerp(k, SCRAP[0], this.shade), Mth.lerp(k, SCRAP[1], this.shade), Mth.lerp(k, SCRAP[2], this.shade));
                }

                if (this.kind == ModParticleProviders.Smoke.Kind.DARK
                    || this.kind == ModParticleProviders.Smoke.Kind.FIRE
                    || this.kind == ModParticleProviders.Smoke.Kind.BLAST
                    || this.kind == ModParticleProviders.Smoke.Kind.PLUME
                    || this.kind == ModParticleProviders.Smoke.Kind.LAUNCH
                    || this.kind == ModParticleProviders.Smoke.Kind.ROCKET
                    || this.kind == ModParticleProviders.Smoke.Kind.WISP
                    || this.kind.puff()) {
                    this.xd = this.xd + Wind.x;
                    this.zd = this.zd + Wind.z;
                }

                this.frame();
            }
        }

        public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
            if (this.held <= 0) {
                if (this.kind != ModParticleProviders.Smoke.Kind.FLAK) {
                    Vec3 eye = camera.getPosition();
                    float a = this.alpha;
                    this.alpha = this.alpha
                        * this.nearFade(
                            new Vec3(
                                Mth.lerp(partialTicks, this.xo, this.x) - eye.x,
                                Mth.lerp(partialTicks, this.yo, this.y) - eye.y,
                                Mth.lerp(partialTicks, this.zo, this.z) - eye.z
                            ),
                            this.getQuadSize(partialTicks)
                        );
                    if (this.alpha > 0.01F) {
                        super.render(buffer, camera, partialTicks);
                    }

                    this.alpha = a;
                } else {
                    Vec3 cam = camera.getPosition();
                    double px = Mth.lerp(partialTicks, this.xo, this.x);
                    double py = Mth.lerp(partialTicks, this.yo, this.y);
                    double pz = Mth.lerp(partialTicks, this.zo, this.z);
                    double d = Math.sqrt((px - cam.x) * (px - cam.x) + (py - cam.y) * (py - cam.y) + (pz - cam.z) * (pz - cam.z));
                    double clear = Math.max(16.0, RenderSystem.getShaderFogStart() * 0.8);
                    if (d <= clear) {
                        super.render(buffer, camera, partialTicks);
                    } else {
                        double k = clear / d;
                        double sx = this.x;
                        double sy = this.y;
                        double sz = this.z;
                        double sxo = this.xo;
                        double syo = this.yo;
                        double szo = this.zo;
                        float size = this.quadSize;
                        this.x = this.xo = cam.x + (px - cam.x) * k;
                        this.y = this.yo = cam.y + (py - cam.y) * k;
                        this.z = this.zo = cam.z + (pz - cam.z) * k;
                        this.quadSize = (float)(size * k);
                        super.render(buffer, camera, partialTicks);
                        this.x = sx;
                        this.y = sy;
                        this.z = sz;
                        this.xo = sxo;
                        this.yo = syo;
                        this.zo = szo;
                        this.quadSize = size;
                    }
                }
            }
        }

        private int openLight() {
            MutableBlockPos p = BlockPos.containing(this.x, this.y, this.z).mutable();

            for (int i = 0; i < 4 && this.level.getBlockState(p).isSolidRender(this.level, p); i++) {
                p.move(0, 1, 0);
            }

            return this.level.hasChunkAt(p) ? LevelRenderer.getLightColor(this.level, p) : 0;
        }

        public int getLightColor(float partialTick) {
            int light = this.openLight();
            if (this.kind != ModParticleProviders.Smoke.Kind.FIRE
                && this.kind != ModParticleProviders.Smoke.Kind.BLAST
                && this.kind != ModParticleProviders.Smoke.Kind.PLUME
                && this.kind != ModParticleProviders.Smoke.Kind.LAUNCH
                && this.kind != ModParticleProviders.Smoke.Kind.WISP) {
                return light;
            } else {
                float life = (float)this.age / this.lifetime;
                int lit = Math.round(
                    Mth.clamp(
                        this.kind == ModParticleProviders.Smoke.Kind.FIRE
                            ? 15.0F - 28.0F * life
                            : (
                                this.kind == ModParticleProviders.Smoke.Kind.PLUME
                                    ? 15.0F - 34.0F * life
                                    : (
                                        this.kind == ModParticleProviders.Smoke.Kind.LAUNCH
                                            ? 15.0F - 200.0F * life
                                            : (this.kind == ModParticleProviders.Smoke.Kind.WISP ? 15.0F - 50.0F * life : 15.0F - 60.0F * life)
                                    )
                            ),
                        0.0F,
                        15.0F
                    )
                );
                int block = Math.max((light & 65535) >> 4, lit);
                return light & -65536 | block << 4;
            }
        }

        public ParticleRenderType getRenderType() {
            return Smokes.ready() ? ParticleRenderType.NO_RENDER : ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }

        static enum Kind {
            DARK,
            FIRE,
            BLAST,
            TRAIL,
            MISSILE,
            EXHAUST,
            GUN,
            DUST,
            HAZE,
            IMPACT,
            IMPACT_DUST,
            PLUME,
            LAUNCH,
            ROCKET,
            FLAK,
            WISP;

            boolean billow() {
                return !this.puff() && !this.motor();
            }

            boolean puff() {
                return this == GUN || this == HAZE || this == IMPACT || this == IMPACT_DUST || this == LAUNCH || this == ROCKET || this == FLAK;
            }

            boolean motor() {
                return this == MISSILE || this == LAUNCH || this == ROCKET;
            }

            float lead() {
                return this != GUN && this != IMPACT && this != LAUNCH && this != FLAK ? (this != IMPACT_DUST && this != ROCKET ? 0.0F : 0.08F) : 0.12F;
            }
        }
    }

    static class Spark extends TextureSheetParticle {
        private final boolean brief;

        Spark(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites, boolean brief) {
            super(level, x, y, z, dx, dy, dz);
            this.brief = brief;
            this.xd = dx;
            this.yd = dy;
            this.zd = dz;
            this.lifetime = brief ? 5 + this.random.nextInt(8) : 20 + this.random.nextInt(30);
            this.quadSize = brief ? 0.05F + this.random.nextFloat() * 0.05F : 0.04F + this.random.nextFloat() * 0.04F;
            this.gravity = brief ? 0.6F : 0.9F;
            this.friction = brief ? 0.92F : 0.97F;
            this.pickSprite(sprites);
        }

        public void tick() {
            super.tick();
            float life = (float)this.age / this.lifetime;
            if (this.brief) {
                this.setColor(1.0F, 0.97F - life * 0.45F, 0.75F - life * 0.6F);
                this.quadSize *= 0.93F;
            } else {
                this.setColor(1.0F, 0.9F - life * 0.6F, 0.45F - life * 0.4F);
            }
        }

        public int getLightColor(float partialTick) {
            return 15728880;
        }

        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
        }
    }

    static class Streak extends TextureSheetParticle {
        private static final float TRAIL = 4.0F;
        private static final float LONGEST = 6.0F;
        private final boolean ember;

        Streak(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites, boolean ember) {
            super(level, x, y, z, dx, dy, dz);
            this.ember = ember;
            this.xd = dx;
            this.yd = dy;
            this.zd = dz;
            this.lifetime = ember ? 6 + this.random.nextInt(6) : 34 + this.random.nextInt(26);
            this.gravity = ember ? 0.05F : 0.55F;
            this.friction = ember ? 0.85F : 0.975F;
            this.quadSize = ember ? 0.14F : 0.22F + this.random.nextFloat() * 0.1F;
            this.pickSprite(sprites);
        }

        public void tick() {
            if (this.onGround && !this.ember && this.age < this.lifetime - 4) {
                this.age = this.lifetime - 4;
            }

            super.tick();
            float life = (float)this.age / this.lifetime;
            if (this.ember) {
                this.setColor(1.0F, 0.75F - 0.4F * life, 0.35F - 0.3F * life);
            } else {
                float g = life < 0.4F ? 1.0F - 0.12F * life / 0.4F : Math.max(0.2F, 0.88F - 1.1F * (life - 0.4F));
                float b = life < 0.4F ? 0.92F - 0.45F * life / 0.4F : Math.max(0.05F, 0.47F - 0.8F * (life - 0.4F));
                this.setColor(1.0F, g, b);
            }

            this.alpha = life > 0.7F ? 1.0F - (life - 0.7F) / 0.3F : 1.0F;
        }

        public void render(VertexConsumer buffer, Camera camera, float partialTick) {
            Vec3 eye = camera.getPosition();
            Vector3f head = new Vector3f(
                (float)(Mth.lerp(partialTick, this.xo, this.x) - eye.x),
                (float)(Mth.lerp(partialTick, this.yo, this.y) - eye.y),
                (float)(Mth.lerp(partialTick, this.zo, this.z) - eye.z)
            );
            Vector3f along = new Vector3f((float)this.xd, (float)this.yd, (float)this.zd);
            float speed = along.length();
            if (speed < 1.0E-5F) {
                along.set(0.0F, 1.0F, 0.0F);
            } else {
                along.div(speed);
            }

            float length = Mth.clamp(speed * 4.0F, this.ember ? 0.05F : 0.2F, 6.0F);
            Vector3f tail = new Vector3f(along).mul(-length).add(head);
            Vector3f side = new Vector3f(along).cross(head);
            if (side.lengthSquared() < 1.0E-10F) {
                side.set(1.0F, 0.0F, 0.0F);
            }

            side.normalize().mul(this.quadSize);
            float u0 = this.getU0();
            float u1 = this.getU1();
            float v0 = this.getV0();
            float v1 = this.getV1();
            int light = this.getLightColor(partialTick);
            this.corner(buffer, head.x - side.x, head.y - side.y, head.z - side.z, u0, v0, light);
            this.corner(buffer, head.x + side.x, head.y + side.y, head.z + side.z, u1, v0, light);
            this.corner(buffer, tail.x + side.x, tail.y + side.y, tail.z + side.z, u1, v1, light);
            this.corner(buffer, tail.x - side.x, tail.y - side.y, tail.z - side.z, u0, v1, light);
            this.corner(buffer, tail.x - side.x, tail.y - side.y, tail.z - side.z, u0, v1, light);
            this.corner(buffer, tail.x + side.x, tail.y + side.y, tail.z + side.z, u1, v1, light);
            this.corner(buffer, head.x + side.x, head.y + side.y, head.z + side.z, u1, v0, light);
            this.corner(buffer, head.x - side.x, head.y - side.y, head.z - side.z, u0, v0, light);
        }

        private void corner(VertexConsumer buffer, float x, float y, float z, float u, float v, int light) {
            buffer.addVertex(x, y, z).setUv(u, v).setColor(this.rCol, this.gCol, this.bCol, this.alpha).setLight(light);
        }

        public int getLightColor(float partialTick) {
            return 15728880;
        }

        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }
}
