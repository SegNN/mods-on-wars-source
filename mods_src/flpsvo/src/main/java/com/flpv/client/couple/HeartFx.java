package com.flpv.client.couple;

import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class HeartFx extends TextureSheetParticle {
   private static final ResourceLocation PICTURE = new ResourceLocation("flpv", "couple_heart");
   private final float side = 0.055F + 0.02F * this.random.nextFloat();
   private final float phase = this.random.nextFloat() * (float) (Math.PI * 2);
   private final double x0;
   private final double z0;

   private HeartFx(ClientLevel var1, Vec3 var2, int var3) {
      super(var1, var2.x, var2.y, var2.z);
      this.age = -var3;
      this.lifetime = 24 + this.random.nextInt(7);
      this.hasPhysics = false;
      this.alpha = 0.0F;
      this.x0 = var2.x;
      this.z0 = var2.z;
      this.setSprite(((TextureAtlas)Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES)).getSprite(PICTURE));
   }

   static void burst(ClientLevel var0, Vec3 var1, int var2) {
      Minecraft var3 = Minecraft.getInstance();
      if (var0 != null && var3.options.particles().get() != ParticleStatus.MINIMAL && !(var3.gameRenderer.getMainCamera().getPosition().distanceToSqr(var1) > 1024.0)) {
         for (int var4 = 0; var4 < var2; var4++) {
            double var5 = (var4 + var0.random.nextDouble() * 0.6) * Math.PI * 2.0 / var2;
            double var7 = 0.1 + 0.06 * var0.random.nextDouble();
            var3.particleEngine.add(new HeartFx(var0, var1.add(Math.cos(var5) * var7, var0.random.nextDouble() * 0.1, Math.sin(var5) * var7), var4 * 4));
         }
      }
   }

   public void tick() {
      this.xo = this.x;
      this.yo = this.y;
      this.zo = this.z;
      if (this.age++ >= this.lifetime) {
         this.remove();
      } else if (this.age >= 0) {
         float var1 = (float)this.age / this.lifetime;
         this.setPos(
            this.x0 + 0.05 * Mth.sin(this.phase + this.age * 0.22F),
            this.y + 0.03 * (1.0 - 0.65 * var1),
            this.z0 + 0.05 * Mth.cos(this.phase * 1.7F + this.age * 0.19F)
         );
         this.alpha = Math.min(1.0F, Math.min(this.age / 4.0F, (1.0F - var1) * 3.2F));
      }
   }

   public float getQuadSize(float var1) {
      float var2 = Mth.clamp((this.age + var1) / 7.0F, 0.0F, 1.0F);
      return this.side * (0.45F + 0.55F * (1.0F - (1.0F - var2) * (1.0F - var2)));
   }

   protected int getLightColor(float var1) {
      int var2 = super.getLightColor(var1);
      return Math.max(var2 & 65535, 176) | var2 & -65536;
   }

   public ParticleRenderType getRenderType() {
      return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
   }
}
