package com.raiiiden.taczadditions.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

public class LaserDotParticle extends TextureSheetParticle {
    protected LaserDotParticle(ClientLevel level, double x, double y, double z, int color) {
        super(level, x, y, z);
        this.lifetime = 1;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.alpha = 1.0F;
        this.quadSize = 0.08F;
        float r = (color >> 16 & 0xFF) / 255.0F;
        float g = (color >> 8 & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        float brightness = 1.8F;
        this.rCol = Math.min(r * brightness, 1.0F);
        this.gCol = Math.min(g * brightness, 1.0F);
        this.bCol = Math.min(b * brightness, 1.0F);
        this.xd = 0.0;
        this.yd = 0.0;
        this.zd = 0.0;
    }

    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    protected int getLightColor(float partialTick) {
        return 15728880;
    }

    public void tick() {
        this.remove();
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteSet;

        public Factory(SpriteSet spriteSet) {
            this.spriteSet = spriteSet;
        }

        public Particle createParticle(SimpleParticleType type, ClientLevel world, double x, double y, double z, double vx, double vy, double vz) {
            int color = (int)vx;
            LaserDotParticle p = new LaserDotParticle(world, x, y, z, color);
            p.pickSprite(this.spriteSet);
            return p;
        }
    }
}
