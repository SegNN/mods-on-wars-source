package com.flpv.inbound.client.fx;

import com.flpv.inbound.client.fx.particle.Fx;
import com.flpv.inbound.client.fx.particle.FxBudget;
import com.flpv.inbound.warhead.GroundMaterial;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

final class Explosions {
   static final int LOBES = 4;

   private Explosions() {
   }

   static void solids(ClientLevel var0, Vec3 var1, float var2, boolean var3, RandomSource var4) {
      float var5 = Fx.density(var1);
      if (var3) {
         Fx.Spec var6 = Fx.smoke()
            .size(Math.min(0.35F, var2 * 0.04F), Math.min(1.4F, var2 * 0.12F))
            .life(50)
            .color(3814448, 9077369)
            .alpha(0.32F)
            .glow(0.6F, 5.0F)
            .drag(0.93F)
            .rise(0.003F)
            .fadeIn(1)
            .fadeFrom(0.35F)
            .budget(FxBudget.DEBRIS);
         int var7 = Math.min(16, Math.round(5.0F * var2 / 4.0F * var5) + 2);

         for (int var8 = 0; var8 < var7; var8++) {
            Vec3 var9 = dir(var4, 0.35);
            Fx.spark()
               .vel(var9.scale(0.25 + var4.nextDouble() * 0.3))
               .size(0.16F, 0.08F)
               .life(18 + var4.nextInt(12))
               .gravity(0.045F)
               .drag(0.97F)
               .streak(1.5F)
               .trail(var6, 0.45F, 0.85F)
               .spawn(var0, var1.add(0.0, var2 * 0.3, 0.0));
         }
      }

      int var10 = Math.round(60.0F * var2 / 4.0F * var5) + 10;

      for (int var11 = 0; var11 < var10; var11++) {
         Vec3 var12 = dir(var4, 0.0);
         Fx.spark()
            .vel(var12.scale(0.4 + var4.nextDouble() * 1.3))
            .life(10 + var4.nextInt(30))
            .gravity(0.04F)
            .drag(0.96F)
            .spawn(var0, var1.add(0.0, var2 * 0.3, 0.0));
      }
   }

   static void fireball(ClientLevel var0, Vec3 var1, float var2, int var3, RandomSource var4) {
      float var5 = (float)(var2 * 1.3);
      Vec3 var6 = var1.add(0.0, var2 * 0.45, 0.0);
      Fx.fireball().vel(0.0, var2 * 0.012, 0.0).size(var5, var5 * 1.08F).life(var3).spawn(var0, var6);

      for (int var7 = 0; var7 < 4; var7++) {
         Vec3 var8 = dir(var4, 0.1);
         float var9 = var5 * (0.5F + 0.2F * var4.nextFloat());
         Fx.fireball()
            .vel(var8.scale(var2 * 0.015).add(0.0, var2 * 0.01, 0.0))
            .size(var9, var9 * 1.12F)
            .life(Math.max(3, var3 - var4.nextInt(var3 / 4 + 1)))
            .spawn(var0, var6.add(var8.scale(var2 * 0.55)));
      }
   }

   static int ballSmoke(float var0, float var1) {
      return Math.round(22.0F * var0 / 4.0F * var1) + 4;
   }

   static void cookoff(ClientLevel var0, Vec3 var1, float var2, RandomSource var3) {
      for (int var4 = 0; var4 < 8; var4++) {
         Vec3 var5 = dir(var3, 0.3);
         Fx.fire()
            .vel(var5.scale(var2 * 0.08))
            .size(var2 * 0.25F, var2 * 0.6F)
            .growFast()
            .life(8 + var3.nextInt(8))
            .drag(0.8F)
            .spawn(var0, var1.add(0.0, var2 * 0.3, 0.0));
      }

      for (int var6 = 0; var6 < 25; var6++) {
         Fx.spark().vel(dir(var3, 0.2).scale(0.3 + var3.nextDouble())).life(10 + var3.nextInt(20)).gravity(0.04F).spawn(var0, var1.add(0.0, 0.5, 0.0));
      }
   }

   static Vec3 dir(RandomSource var0, double var1) {
      double var3 = var1 + (1.0 - var1) * var0.nextDouble();
      double var5 = var0.nextDouble() * (float) (Math.PI * 2);
      double var7 = Math.sqrt(1.0 - var3 * var3);
      return new Vec3(Math.cos(var5) * var7, var3, Math.sin(var5) * var7);
   }

   static int rgb(GroundMaterial var0) {
      return (int)(var0.r * 255.0F) << 16 | (int)(var0.g * 255.0F) << 8 | (int)(var0.b * 255.0F);
   }
}
