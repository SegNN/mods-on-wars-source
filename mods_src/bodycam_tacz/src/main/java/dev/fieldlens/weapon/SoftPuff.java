package dev.fieldlens.weapon;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.fieldlens.weapon.mixin.ParticleSprites;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.resources.ResourceLocation;

public final class SoftPuff extends TextureSheetParticle {
    private final SpriteSet sprites;
    private final float startSize;
    private final float opacity;
    private final boolean flame;

    public SoftPuff(
        ClientLevel level,
        double x,
        double y,
        double z,
        double vx,
        double vy,
        double vz,
        float size,
        int life,
        float red,
        float green,
        float blue,
        boolean flame
    ) {
        this(level, x, y, z, vx, vy, vz, size, life, red, green, blue, flame, flame ? 0.8F : 0.16F);
    }

    public SoftPuff(
        ClientLevel level,
        double x,
        double y,
        double z,
        double vx,
        double vy,
        double vz,
        float size,
        int life,
        float red,
        float green,
        float blue,
        boolean flame,
        float opacity
    ) {
        this(level, x, y, z, vx, vy, vz, size, life, red, green, blue, flame, opacity, "smoke");
    }

    public SoftPuff(
        ClientLevel level,
        double x,
        double y,
        double z,
        double vx,
        double vy,
        double vz,
        float size,
        int life,
        float red,
        float green,
        float blue,
        boolean flame,
        float opacity,
        String texture
    ) {
        super(level, x, y, z);
        this.flame = flame;
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.sprites = ((ParticleSprites)Minecraft.getInstance().particleEngine).bodycam$sprites().get(new ResourceLocation("minecraft", flame ? "flame" : texture));
        this.startSize = size;
        this.quadSize = size;
        this.lifetime = life;
        this.rCol = red;
        this.gCol = green;
        this.bCol = blue;
        this.opacity = Math.max(0.0F, Math.min(1.0F, opacity));
        this.alpha = this.opacity;
        this.hasPhysics = false;
        this.friction = 0.94F;
        if (this.sprites == null) {
            this.remove();
        } else {
            this.setSpriteFromAge(this.sprites);
        }
    }

    public void render(VertexConsumer buffer, Camera camera, float partial) {
        if (!this.flame || !WeaponShaderPolicy.blocked()) {
            super.render(buffer, camera, partial);
        }
    }

    public void tick() {
        super.tick();
        if (this.isAlive() && this.sprites != null) {
            float t = (float)this.age / this.lifetime;
            this.quadSize = this.startSize * (this.flame ? 1.0F - t * 0.25F : 1.0F + t * 1.8F);
            this.alpha = this.opacity * (1.0F - t) * (this.flame ? 1.0F : Math.min(1.0F, t * 8.0F));
            if (!this.flame) {
                this.yd += 7.0E-4;
                this.xd = this.xd + Math.sin(this.age * 0.31 + this.x) * 8.0E-5;
            }

            this.setSpriteFromAge(this.sprites);
        }
    }

    protected int getLightColor(float partial) {
        return this.flame ? 15728880 : super.getLightColor(partial);
    }

    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
