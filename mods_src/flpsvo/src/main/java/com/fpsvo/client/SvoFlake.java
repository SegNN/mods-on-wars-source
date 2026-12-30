package com.fpsvo.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap.Types;

final class SvoFlake extends TextureSheetParticle {
   private final float phase;
   private final float baseAlpha;
   private final float fall;
   private final float windShare;
   private final boolean puff;
   private final MutableBlockPos probe = new MutableBlockPos();
   private int light;

   SvoFlake(
      ClientLevel var1,
      double var2,
      double var4,
      double var6,
      double var8,
      double var10,
      double var12,
      TextureAtlasSprite var14,
      float var15,
      int var16,
      float var17,
      float var18,
      float var19,
      boolean var20
   ) {
      super(var1, var2, var4, var6);
      this.setSprite(var14);
      this.xd = var8;
      this.yd = var10;
      this.zd = var12;
      this.quadSize = var15;
      this.lifetime = var16;
      this.hasPhysics = false;
      this.gravity = 0.0F;
      this.friction = 1.0F;
      this.phase = this.random.nextFloat() * (float) (Math.PI * 2);
      this.baseAlpha = var17;
      this.fall = var18;
      this.windShare = var19;
      this.puff = var20;
      this.alpha = 0.0F;
      this.roll = this.oRoll = this.random.nextFloat() * (float) (Math.PI * 2);
      this.light = super.getLightColor(0.0F);
   }

   protected int getLightColor(float var1) {
      return this.light;
   }

   public void tick() {
      this.xo = this.x;
      this.yo = this.y;
      this.zo = this.z;
      this.oRoll = this.roll;
      if (this.age++ >= this.lifetime) {
         this.remove();
      } else {
         if (this.puff) {
            this.xd *= 0.92;
            this.zd *= 0.92;
            this.yd = this.yd * 0.9 + 0.004;
            this.quadSize *= 1.035F;
         } else {
            float var1 = SvoClient.gust(this.age * 0.11F + this.phase);
            double var2 = SvoClient.windX * var1 * this.windShare + Mth.sin(this.age * 0.17F + this.phase) * 0.018F;
            double var4 = SvoClient.windZ * var1 * this.windShare + Mth.cos(this.age * 0.13F + this.phase) * 0.018F;
            this.xd = this.xd + (var2 - this.xd) * 0.12;
            this.zd = this.zd + (var4 - this.zd) * 0.12;
            this.yd = this.yd + (-this.fall + Mth.sin(this.age * 0.23F + this.phase) * 0.012F - this.yd) * 0.1;
            this.roll = this.roll + (0.02F + this.windShare * 0.04F);
         }

         this.x = this.x + this.xd;
         this.y = this.y + this.yd;
         this.z = this.z + this.zd;
         this.setPos(this.x, this.y, this.z);
         if (!this.puff && this.y < this.level.getHeight(Types.MOTION_BLOCKING, Mth.floor(this.x), Mth.floor(this.z))) {
            this.remove();
         } else if (!this.puff && SvoClient.inCabin(this.x, this.y, this.z)) {
            this.remove();
         } else if (this.age % 3 == 0 && !this.level.getBlockState(this.probe.set(this.x, this.y, this.z)).isAir()) {
            this.remove();
         } else {
            if ((this.age & 3) == 0) {
               this.light = super.getLightColor(0.0F);
            }

            float var6 = Math.min(1.0F, this.age / 8.0F);
            float var7 = Math.min(1.0F, (this.lifetime - this.age) / 15.0F);
            this.alpha = this.baseAlpha * var6 * var7;
         }
      }
   }

   public ParticleRenderType getRenderType() {
      return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
   }
}
