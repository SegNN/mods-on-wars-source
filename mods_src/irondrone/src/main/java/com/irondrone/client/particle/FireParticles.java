package com.irondrone.client.particle;


import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import com.irondrone.IronDrone;
import com.irondrone.client.AfterShaders;
import com.irondrone.client.ClientConfig;
import com.irondrone.client.Fires;
import com.irondrone.client.PixelBlasts;
import com.irondrone.client.Wind;
import com.irondrone.mixin.ParticleEngineAccessor;
import com.irondrone.registry.ModParticles;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.Queue;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.texture.TextureManager;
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

public final class FireParticles {
    private static final double FLAME_BELOW = 0.06;
    private static final double FLAME_WIDTH = 0.55;
    private static final double FLAME_HEIGHT = 1.1;
    static final ParticleRenderType FIRE = new ParticleRenderType() {
        @Nullable
        public BufferBuilder begin(Tesselator tesselator, TextureManager textures) {
            return AfterShaders.deferring() ? tesselator.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL) : null;
        }

        @Override
        public String toString() {
            return "IRONDRONE_FIRE";
        }
    };
    private static boolean listening;
    private static boolean warned;

    private FireParticles() {
    }

    static void done() {
        Fires.drawGlows();
    }

    static void register(RegisterParticleProvidersEvent event) {
        event.registerSpecial(
            (ParticleType)ModParticles.FIREBALL.get(), (o, level, x, y, z, dx, dy, dz) -> new FireParticles.Fire(level, x, y, z, dx, dy, dz, false)
        );
        event.registerSpecial(
            (ParticleType)ModParticles.FLAME_JET.get(), (o, level, x, y, z, dx, dy, dz) -> new FireParticles.Fire(level, x, y, z, dx, dy, dz, true)
        );
        event.registerSpecial(
            (ParticleType)ModParticles.FIREBALL_BIG.get(), (o, level, x, y, z, dx, dy, dz) -> new FireParticles.Billow(level, x, y, z, (float)dx, dy)
        );
        event.registerSpecial(
            (ParticleType)ModParticles.FIRE_DEBRIS.get(), (o, level, x, y, z, dx, dy, dz) -> new FireParticles.Debris(level, x, y, z, dx, dy, dz)
        );
        if (!listening) {
            listening = true;
            NeoForge.EVENT_BUS.addListener(EventPriority.LOW, (RenderLevelStageEvent e) -> {
                if (e.getStage() == Stage.AFTER_BLOCK_ENTITIES) {
                    drawAll(e.getCamera(), e.getPartialTick().getGameTimeDeltaPartialTick(false), e.getFrustum());
                }
            });
        }
    }

    private static void drawAll(Camera camera, float partialTick, @Nullable Frustum frustum) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && Fires.ready() && !AfterShaders.deferring()) {
            Queue<Particle> queue = ((ParticleEngineAccessor)mc.particleEngine).irondrone$particles().get(FIRE);
            if (queue != null && !queue.isEmpty()) {
                Fires.drawSolid(buffer -> {
                    for (Particle p : queue) {
                        if (frustum == null || frustum.isVisible(p.getRenderBoundingBox(partialTick))) {
                            try {
                                p.render(buffer, camera, partialTick);
                            } catch (RuntimeException var8) {
                                if (!warned) {
                                    warned = true;
                                    IronDrone.LOGGER.error("Could not draw a fire particle", var8);
                                }
                            }
                        }
                    }
                });
            }
        }
    }

    static VertexConsumer out(VertexConsumer buffer) {
        return AfterShaders.deferring() ? AfterShaders.defer(Fires.WORLD) : buffer;
    }

    public static void tongue(double x, double y, double z, float height, int ticks, float heat) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && Fires.ready()) {
            mc.particleEngine.add(new FireParticles.Tongue(mc.level, x, y, z, height, ticks, heat));
        }
    }

    static void ember(
        VertexConsumer out, Camera camera, double px, double py, double pz, double vx, double vy, double vz, float size, float seed, float life, float amount
    ) {
        Vec3 c = new Vec3(px, py, pz);
        Vec3 v = new Vec3(vx, vy, vz);
        double speed = v.length();
        double length = Math.min(2.0, speed * 1.2);
        if (!(length < size * 1.5) && !(c.lengthSqr() < 1.0E-6)) {
            Vec3 dir = v.scale(1.0 / speed);
            Vec3 side = dir.cross(c);
            if (side.lengthSqr() < 1.0E-10) {
                side = new Vec3(camera.getLeftVector());
            }

            side = side.normalize().scale(size);
            Fires.draw(out, null, c.subtract(dir.scale(length * 0.5)), side, dir.scale(length * 0.5 + size), 3, seed, life, amount, 0.0F);
        } else {
            Fires.draw(out, null, c, new Vec3(camera.getLeftVector()).scale(size), new Vec3(camera.getUpVector()).scale(size), 3, seed, life, amount, 0.0F);
        }
    }

    static class Billow extends FireParticles.Blaze {
        private final float startSize;
        private int held;

        Billow(ClientLevel level, double x, double y, double z, float size, double rise) {
            super(level, x, y, z);
            this.xd = this.random.nextGaussian() * 0.012;
            this.yd = rise;
            this.zd = this.random.nextGaussian() * 0.012;
            this.lifetime = 38 + this.random.nextInt(26);
            this.startSize = size <= 0.0F ? 2.0F : size;
            this.size = this.startSize * 0.4F;
            this.friction = 0.93F;
            this.gravity = -0.004F;
            this.soot = 0.75F;
        }

        void hold(int ticks) {
            this.held = ticks;
        }

        @Override
        boolean shown() {
            return this.held <= 0;
        }

        @Override
        float burnt(float life) {
            return Mth.clamp(life * 1.1F, 0.0F, 1.0F);
        }

        public void tick() {
            if (this.held > 0) {
                this.held--;
                this.xo = this.x;
                this.yo = this.y;
                this.zo = this.z;
            } else {
                super.tick();
                float life = (float)this.age / this.lifetime;
                float grown = 1.0F - (1.0F - life) * (1.0F - life) * (1.0F - life) * (1.0F - life);
                this.size = this.startSize * (0.4F + 0.6F * grown) * 1.15F;
                this.amount = Math.min(1.0F, (this.age + 1) / 2.0F) * (life < 0.7F ? 1.0F : 1.0F - (life - 0.7F) / 0.3F);
                this.xd = this.xd + Wind.x * 0.5;
                this.zd = this.zd + Wind.z * 0.5;
            }
        }
    }

    abstract static class Blaze extends Particle {
        int kind = 0;
        final float seed;
        float amount = 1.0F;
        float size;
        float soot = 0.6F;

        Blaze(ClientLevel level, double x, double y, double z) {
            super(level, x, y, z);
            this.seed = this.random.nextFloat();
            this.hasPhysics = false;
        }

        boolean shown() {
            return true;
        }

        float burnt(float life) {
            return life;
        }

        public void render(VertexConsumer buffer, Camera camera, float partialTick) {
            if (this.shown() && !(this.amount < 0.01F) && !(this.size <= 0.0F)) {
                Vec3 eye = camera.getPosition();
                double px = Mth.lerp(partialTick, this.xo, this.x) - eye.x;
                double py = Mth.lerp(partialTick, this.yo, this.y) - eye.y;
                double pz = Mth.lerp(partialTick, this.zo, this.z) - eye.z;
                float life = Mth.clamp((this.age + partialTick) / Math.max(1, this.lifetime), 0.0F, 1.0F);
                Vec3 across;
                Vec3 up;
                Vec3 centre;
                if (this.kind == 1) {
                    double height = this.size * 1.1;
                    Vec3 rise = new Vec3(0.0, height, 0.0);
                    Vec3 side = new Vec3(pz, 0.0, -px);
                    double l = side.length();
                    side = l > 1.0E-4 ? side.scale(1.0 / l) : new Vec3(camera.getLeftVector());
                    across = side.scale(this.size * 0.55);
                    up = rise;
                    centre = new Vec3(px, py, pz).add(rise);
                } else {
                    across = new Vec3(camera.getLeftVector()).scale(this.size);
                    up = new Vec3(camera.getUpVector()).scale(this.size);
                    centre = new Vec3(px, py, pz);
                }

                Fires.draw(FireParticles.out(buffer), null, centre, across, up, this.kind, this.seed, this.burnt(life), this.amount, this.soot);
            }
        }

        public AABB getRenderBoundingBox(float partialTicks) {
            return this.getBoundingBox().inflate(this.size * (this.kind == 1 ? 2.4 : 1.2) + 0.5);
        }

        public ParticleRenderType getRenderType() {
            return Fires.ready() ? FireParticles.FIRE : ParticleRenderType.NO_RENDER;
        }
    }

    static class Debris extends FireParticles.Blaze {
        private float full;
        private boolean streamer;

        Debris(ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            super(level, x, y, z);
            this.xd = dx;
            this.yd = dy;
            this.zd = dz;
            this.hasPhysics = true;
            this.lifetime = 26 + this.random.nextInt(30);
            this.gravity = 0.5F;
            this.friction = 0.985F;
            this.full = 0.16F + this.random.nextFloat() * 0.14F;
            this.size = this.full * 1.5F;
            this.soot = 0.5F;
        }

        public Particle scale(float k) {
            this.full *= k;
            this.size = this.full * 1.5F;
            if (k >= 1.5F) {
                this.streamer = true;
                this.lifetime = 60 + this.random.nextInt(40);
            }

            return this;
        }

        @Override
        float burnt(float life) {
            return 0.1F + 0.5F * life;
        }

        public void tick() {
            if (this.onGround) {
                for (int i = 0; i < 3 + (this.streamer ? 4 : 0); i++) {
                    this.level
                        .addParticle(
                            (ParticleOptions)ModParticles.EMBER.get(),
                            this.x,
                            this.y + 0.1,
                            this.z,
                            this.random.nextGaussian() * 0.08,
                            0.08 + this.random.nextDouble() * 0.1,
                            this.random.nextGaussian() * 0.08
                        );
                }

                if (this.full > 0.22F && this.random.nextFloat() < (this.streamer ? 0.9F : 0.55F)) {
                    PixelBlasts.smoulder(this.x, this.y, this.z, this.full);
                }

                this.remove();
            } else {
                super.tick();
                float life = (float)this.age / this.lifetime;
                this.size = this.full * 1.5F * (1.0F - 0.4F * life);
                this.amount = life < 0.8F ? 1.0F : 1.0F - (life - 0.8F) / 0.2F;
                float trail = Math.max(1.0F, this.full / 0.22F);
                if (ClientConfig.ownBlasts()) {
                    if (life < 0.85F && this.age % (this.streamer ? 1 : 2) == 0) {
                        PixelBlasts.thread(new Vec3(this.x, this.y, this.z), Math.min(trail, 2.6F) * (this.streamer ? 1.4 : 1.0), this.streamer);
                    }
                } else {
                    for (int i = 0; i < 2; i++) {
                        double k = i * 0.5;
                        Particle wisp = Minecraft.getInstance()
                            .particleEngine
                            .createParticle(
                                (ParticleOptions)ModParticles.DEBRIS_SMOKE.get(),
                                Mth.lerp(k, this.x, this.xo),
                                Mth.lerp(k, this.y, this.yo),
                                Mth.lerp(k, this.z, this.zo),
                                this.xd * 0.06 + this.random.nextGaussian() * 0.008,
                                this.yd * 0.06 + 0.01,
                                this.zd * 0.06 + this.random.nextGaussian() * 0.008
                            );
                        if (wisp != null && trail > 1.05F) {
                            wisp.scale(Math.min(trail, 2.6F));
                        }
                    }
                }

                if (this.streamer && this.age % 2 == 0 && life < 0.85F && !ClientConfig.ownBlasts()) {
                    Particle dark = Minecraft.getInstance()
                        .particleEngine
                        .createParticle(
                            (ParticleOptions)ModParticles.DARK_SMOKE.get(),
                            this.x,
                            this.y,
                            this.z,
                            this.random.nextGaussian() * 0.01,
                            0.01,
                            this.random.nextGaussian() * 0.01
                        );
                    if (dark != null) {
                        dark.scale(0.55F + 0.25F * (1.0F - life));
                    }
                }

                if (this.age % 3 == 0) {
                    this.level
                        .addAlwaysVisibleParticle(
                            (ParticleOptions)ModParticles.EMBER.get(),
                            true,
                            this.x,
                            this.y,
                            this.z,
                            this.xd * 0.2 + this.random.nextGaussian() * 0.02,
                            this.yd * 0.2,
                            this.zd * 0.2 + this.random.nextGaussian() * 0.02
                        );
                }
            }
        }
    }

    static class Fire extends FireParticles.Blaze {
        private final float full;

        Fire(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, boolean jet) {
            super(level, x, y, z);
            this.xd = dx;
            this.yd = dy;
            this.zd = dz;
            this.lifetime = jet ? 4 + this.random.nextInt(4) : 12 + this.random.nextInt(12);
            this.full = jet ? 0.14F + this.random.nextFloat() * 0.08F : 0.4F + this.random.nextFloat() * 0.5F;
            this.size = this.full * 0.6F;
            this.friction = 0.85F;
            this.gravity = jet ? 0.0F : -0.02F;
            this.kind = !jet && !(Math.hypot(dx, dz) < 0.06) ? 0 : 1;
            this.soot = jet ? 0.2F : 0.6F;
        }

        public void tick() {
            super.tick();
            float life = (float)this.age / this.lifetime;
            this.size = this.full * Math.min(1.0F, 0.6F + 1.6F * life) * (this.kind == 1 ? 1.0F : 1.1F);
            this.amount = Math.min(1.0F, this.age / 2.0F) * (life < 0.65F ? 1.0F : 1.0F - (life - 0.65F) / 0.35F);
        }
    }

    static class Tongue extends FireParticles.Blaze {
        private final float height;
        private final float heat;

        Tongue(ClientLevel level, double x, double y, double z, float height, int ticks, float heat) {
            super(level, x, y, z);
            this.height = height;
            this.heat = Mth.clamp(heat, 0.0F, 1.0F);
            this.lifetime = Math.max(4, ticks);
            this.kind = 1;
            this.soot = 0.35F;
            this.gravity = 0.0F;
            this.friction = 0.9F;
            this.xd = this.random.nextGaussian() * 0.004;
            this.yd = 0.01 + this.random.nextDouble() * 0.015;
            this.zd = this.random.nextGaussian() * 0.004;
            this.amount = 0.0F;
            this.size = height * 0.3F;
        }

        @Override
        float burnt(float life) {
            return Mth.clamp(0.1F + 0.55F * life + 0.45F * (1.0F - this.heat), 0.0F, 1.0F);
        }

        public void tick() {
            super.tick();
            float life = (float)this.age / this.lifetime;
            this.size = this.height / 2.2F * (0.55F + 0.45F * Mth.sqrt(Math.min(1.0F, life / 0.6F)));
            this.amount = Math.min(1.0F, this.age / 3.0F) * (life < 0.6F ? 1.0F : 1.0F - (life - 0.6F) / 0.4F);
        }
    }
}
