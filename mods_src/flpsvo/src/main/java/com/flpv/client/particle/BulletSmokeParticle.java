package com.flpv.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

public class BulletSmokeParticle extends TextureSheetParticle {
   private final SpriteSet sprites;
   private final float spinSpeed;

   protected BulletSmokeParticle(ClientLevel var1, double var2, double var4, double var6, double var8, double var10, double var12, SpriteSet var14) {
      super(var1, var2, var4, var6);
      this.sprites = var14;
      this.xd = var8;
      this.yd = var10;
      this.zd = var12;
      this.friction = 0.86F;
      this.gravity = 0.0F;
      this.hasPhysics = false;
      this.lifetime = 7 + this.random.nextInt(3);
      this.quadSize = 0.09F + this.random.nextFloat() * 0.05F;
      float var15 = 0.36F + this.random.nextFloat() * 0.1F;
      this.setColor(var15, var15, var15);
      this.alpha = 0.42F;
      this.roll = this.random.nextFloat() * (float) (Math.PI * 2);
      this.oRoll = this.roll;
      this.spinSpeed = (this.random.nextBoolean() ? 1.0F : -1.0F) * (0.4F + this.random.nextFloat() * 0.5F);
      this.setSpriteFromAge(var14);
   }

   public ParticleRenderType getRenderType() {
      return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
   }

   public void tick() {
      this.oRoll = this.roll;
      this.roll = this.roll + this.spinSpeed;
      super.tick();
      this.setSpriteFromAge(this.sprites);
      float var1 = (float)this.age / this.lifetime;
      this.alpha = (1.0F - var1) * 0.42F;
      this.quadSize *= 1.03F;
   }

   public static class Provider implements ParticleProvider<SimpleParticleType> {
      private final SpriteSet sprites;

      public Provider(SpriteSet var1) {
         this.sprites = var1;
      }

      public Particle createParticle(SimpleParticleType var1, ClientLevel var2, double var3, double var5, double var7, double var9, double var11, double var13) {
         return new BulletSmokeParticle(var2, var3, var5, var7, var9, var11, var13, this.sprites);
      }
   }
}
