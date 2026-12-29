package com.example.remotec4.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class C4ExplosionParticles {
    private C4ExplosionParticles() {
    }

    public static ParticleProvider<SimpleParticleType> environment(SpriteSet sprites, C4ExplosionParticles.EnvironmentKind kind) {
        return new C4ExplosionParticles.EnvironmentProvider(sprites, kind);
    }

    private abstract static class Animated extends TextureSheetParticle {
        private final SpriteSet sprites;

        protected Animated(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
            super(level, x, y, z);
            this.sprites = sprites;
        }

        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }

        public void tick() {
            super.tick();
            if (!this.removed) {
                this.setSpriteFromAge(this.sprites);
                this.updateAppearance();
            }
        }

        protected void updateAppearance() {
        }

        protected float progress(float partialTick) {
            return Mth.clamp((this.age + partialTick) / this.lifetime, 0.0F, 1.0F);
        }

        protected void begin() {
            this.setSpriteFromAge(this.sprites);
            this.updateAppearance();
        }
    }

    public static final class Cluster extends C4ExplosionParticles.Animated {
        private final float startingSize;

        private Cluster(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, SpriteSet sprites) {
            super(level, x, y, z, sprites);
            this.lifetime = 13 + this.random.nextInt(7);
            this.startingSize = 1.0F + this.random.nextFloat() * 0.45F;
            this.friction = 0.94F;
            this.gravity = -0.005F;
            this.hasPhysics = false;
            this.xd = xSpeed * 0.35;
            this.yd = ySpeed * 0.3 + 0.015;
            this.zd = zSpeed * 0.35;
            this.setColor(1.0F, 0.94F, 0.8F);
            this.begin();
        }

        @Override
        protected void updateAppearance() {
            this.setAlpha(0.88F * (1.0F - this.progress(0.0F)));
        }

        public float getQuadSize(float partialTick) {
            return this.startingSize + 0.7F * this.progress(partialTick);
        }

        public int getLightColor(float partialTick) {
            return 15728880;
        }

        public static final class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            public Particle createParticle(
                SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed
            ) {
                return new C4ExplosionParticles.Cluster(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites);
            }
        }
    }

    public static enum EnvironmentKind {
        SAND_DEBRIS,
        SAND_DUST,
        WATER_BUBBLE,
        WATER_SPLASH,
        WATER_MIST;
    }

    private static final class EnvironmentParticle extends C4ExplosionParticles.Animated {
        private final C4ExplosionParticles.EnvironmentKind kind;
        private final float startingSize;

        private EnvironmentParticle(
            ClientLevel level,
            double x,
            double y,
            double z,
            double xSpeed,
            double ySpeed,
            double zSpeed,
            SpriteSet sprites,
            C4ExplosionParticles.EnvironmentKind kind
        ) {
            super(level, x, y, z, sprites);
            this.kind = kind;
            switch (kind) {
                case SAND_DEBRIS:
                    this.lifetime = 22 + this.random.nextInt(17);
                    this.startingSize = 0.16F + this.random.nextFloat() * 0.16F;
                    this.friction = 0.88F;
                    this.gravity = 0.075F;
                    this.hasPhysics = true;
                    this.xd = xSpeed;
                    this.yd = ySpeed + 0.1 + this.random.nextDouble() * 0.16;
                    this.zd = zSpeed;
                    this.setColor(0.9F, 0.76F, 0.52F);
                    break;
                case SAND_DUST:
                    this.lifetime = 34 + this.random.nextInt(13);
                    this.startingSize = 0.48F + this.random.nextFloat() * 0.36F;
                    this.friction = 0.94F;
                    this.gravity = -0.001F;
                    this.hasPhysics = false;
                    this.xd = xSpeed * 0.72;
                    this.yd = Math.max(0.018, ySpeed * 0.4 + 0.025);
                    this.zd = zSpeed * 0.72;
                    this.setColor(0.86F, 0.7F, 0.46F);
                    break;
                case WATER_BUBBLE:
                    this.lifetime = 32 + this.random.nextInt(22);
                    this.startingSize = 0.18F + this.random.nextFloat() * 0.2F;
                    this.friction = 0.96F;
                    this.gravity = -0.018F;
                    this.hasPhysics = false;
                    this.xd = xSpeed * 0.75;
                    this.yd = Math.max(0.035, ySpeed * 0.45 + 0.035);
                    this.zd = zSpeed * 0.75;
                    this.setColor(0.78F, 0.9F, 1.0F);
                    break;
                case WATER_SPLASH:
                    this.lifetime = 12 + this.random.nextInt(10);
                    this.startingSize = 0.2F + this.random.nextFloat() * 0.28F;
                    this.friction = 0.9F;
                    this.gravity = 0.045F;
                    this.hasPhysics = true;
                    this.xd = xSpeed;
                    this.yd = ySpeed + 0.07 + this.random.nextDouble() * 0.12;
                    this.zd = zSpeed;
                    this.setColor(0.78F, 0.91F, 1.0F);
                    break;
                case WATER_MIST:
                    this.lifetime = 42 + this.random.nextInt(18);
                    this.startingSize = 0.62F + this.random.nextFloat() * 0.42F;
                    this.friction = 0.94F;
                    this.gravity = -0.002F;
                    this.hasPhysics = false;
                    this.xd = xSpeed * 0.62;
                    this.yd = Math.max(0.012, ySpeed * 0.3 + 0.018);
                    this.zd = zSpeed * 0.62;
                    this.setColor(0.78F, 0.89F, 0.98F);
                    break;
                default:
                    throw new IllegalStateException("Unhandled environmental particle kind: " + kind);
            }

            this.begin();
        }

        @Override
        protected void updateAppearance() {
            float fade = Mth.clamp((this.lifetime - this.age) / 12.0F, 0.0F, 1.0F);
            switch (this.kind) {
                case SAND_DEBRIS:
                    this.setAlpha(1.0F - this.progress(0.0F));
                    break;
                case SAND_DUST:
                    this.setAlpha(0.55F * fade);
                    break;
                case WATER_BUBBLE:
                    this.setAlpha(0.86F * (1.0F - this.progress(0.0F) * 0.35F));
                    break;
                case WATER_SPLASH:
                    this.setAlpha(0.9F * (1.0F - this.progress(0.0F)));
                    break;
                case WATER_MIST:
                    this.setAlpha(0.46F * fade);
            }
        }

        public float getQuadSize(float partialTick) {
            float progress = this.progress(partialTick);

            return switch (this.kind) {
                case SAND_DEBRIS -> this.startingSize * (1.0F - 0.35F * progress);
                case SAND_DUST -> this.startingSize + 0.4F * progress;
                case WATER_BUBBLE -> this.startingSize * (1.0F - 0.3F * progress);
                case WATER_SPLASH -> this.startingSize * (1.0F - 0.55F * progress);
                case WATER_MIST -> this.startingSize + 0.9F * progress;
            };
        }

        public int getLightColor(float partialTick) {
            return this.kind != C4ExplosionParticles.EnvironmentKind.SAND_DEBRIS && this.kind != C4ExplosionParticles.EnvironmentKind.SAND_DUST
                ? 15728880
                : super.getLightColor(partialTick);
        }
    }

    private record EnvironmentProvider(SpriteSet sprites, C4ExplosionParticles.EnvironmentKind kind) implements ParticleProvider<SimpleParticleType> {
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            return new C4ExplosionParticles.EnvironmentParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites, this.kind);
        }
    }

    public static final class Flash extends C4ExplosionParticles.Animated {
        private Flash(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
            super(level, x, y, z, sprites);
            this.lifetime = 7;
            this.hasPhysics = false;
            this.setColor(1.0F, 1.0F, 1.0F);
            this.begin();
        }

        @Override
        protected void updateAppearance() {
            float fade = 1.0F - this.progress(0.0F);
            this.setAlpha(0.78F * fade * fade);
        }

        public float getQuadSize(float partialTick) {
            return 1.55F + 1.55F * this.progress(partialTick);
        }

        public int getLightColor(float partialTick) {
            return 15728880;
        }

        public static final class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            public Particle createParticle(
                SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed
            ) {
                return new C4ExplosionParticles.Flash(level, x, y, z, this.sprites);
            }
        }
    }

    public static final class LargeSmoke extends C4ExplosionParticles.Animated {
        private final float startingSize;

        private LargeSmoke(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, SpriteSet sprites) {
            super(level, x, y, z, sprites);
            this.lifetime = 100 + this.random.nextInt(8);
            this.startingSize = 1.2F + this.random.nextFloat() * 0.6F;
            this.friction = 0.97F;
            this.gravity = -0.001F;
            this.hasPhysics = false;
            this.xd = xSpeed * 0.7;
            this.yd = Math.max(0.018, ySpeed * 0.3 + 0.025);
            this.zd = zSpeed * 0.7;
            float shade = 0.28F + this.random.nextFloat() * 0.1F;
            this.setColor(shade, shade * 0.96F, shade * 0.92F);
            this.begin();
        }

        @Override
        protected void updateAppearance() {
            float fade = Mth.clamp((this.lifetime - this.age) / 20.0F, 0.0F, 1.0F);
            this.setAlpha(0.48F * fade);
        }

        public float getQuadSize(float partialTick) {
            return this.startingSize + 2.75F * this.progress(partialTick);
        }

        public static final class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            public Particle createParticle(
                SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed
            ) {
                return new C4ExplosionParticles.LargeSmoke(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites);
            }
        }
    }

    public static final class Shockwave extends C4ExplosionParticles.Animated {
        private Shockwave(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
            super(level, x, y, z, sprites);
            this.lifetime = 12;
            this.hasPhysics = false;
            this.setColor(0.95F, 0.95F, 0.95F);
            this.begin();
        }

        @Override
        protected void updateAppearance() {
            float fade = 1.0F - this.progress(0.0F);
            this.setAlpha(0.24F * fade);
        }

        public float getQuadSize(float partialTick) {
            return 0.65F + 3.0F * this.progress(partialTick);
        }

        public int getLightColor(float partialTick) {
            return 15728880;
        }

        public static final class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            public Particle createParticle(
                SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed
            ) {
                return new C4ExplosionParticles.Shockwave(level, x, y, z, this.sprites);
            }
        }
    }

    public static final class Smoke extends C4ExplosionParticles.Animated {
        private final float startingSize;

        private Smoke(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, SpriteSet sprites) {
            super(level, x, y, z, sprites);
            this.lifetime = 100 + this.random.nextInt(8);
            this.startingSize = 0.55F + this.random.nextFloat() * 0.35F;
            this.friction = 0.97F;
            this.gravity = -0.001F;
            this.hasPhysics = false;
            this.xd = xSpeed * 0.85;
            this.yd = Math.max(0.02, ySpeed * 0.4 + 0.035);
            this.zd = zSpeed * 0.85;
            float shade = 0.23F + this.random.nextFloat() * 0.13F;
            this.setColor(shade, shade * 0.96F, shade * 0.9F);
            this.begin();
        }

        @Override
        protected void updateAppearance() {
            float fade = Mth.clamp((this.lifetime - this.age) / 20.0F, 0.0F, 1.0F);
            this.setAlpha(0.62F * fade);
        }

        public float getQuadSize(float partialTick) {
            return this.startingSize + 1.65F * this.progress(partialTick);
        }

        public static final class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            public Particle createParticle(
                SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed
            ) {
                return new C4ExplosionParticles.Smoke(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites);
            }
        }
    }

    public static final class Spark extends C4ExplosionParticles.Animated {
        private final float startingSize;

        private Spark(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, SpriteSet sprites) {
            super(level, x, y, z, sprites);
            this.lifetime = 12 + this.random.nextInt(10);
            this.startingSize = 0.08F + this.random.nextFloat() * 0.08F;
            this.friction = 0.88F;
            this.gravity = 0.1F;
            this.xd = xSpeed;
            this.yd = ySpeed + 0.13;
            this.zd = zSpeed;
            this.setColor(0.88F + this.random.nextFloat() * 0.12F, 0.92F + this.random.nextFloat() * 0.08F, 1.0F);
            this.begin();
        }

        @Override
        protected void updateAppearance() {
            this.setAlpha(1.0F - this.progress(0.0F));
        }

        public float getQuadSize(float partialTick) {
            return this.startingSize * (1.0F - 0.65F * this.progress(partialTick));
        }

        public int getLightColor(float partialTick) {
            return 15728880;
        }

        public static final class Provider implements ParticleProvider<SimpleParticleType> {
            private final SpriteSet sprites;

            public Provider(SpriteSet sprites) {
                this.sprites = sprites;
            }

            public Particle createParticle(
                SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed
            ) {
                return new C4ExplosionParticles.Spark(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites);
            }
        }
    }
}
