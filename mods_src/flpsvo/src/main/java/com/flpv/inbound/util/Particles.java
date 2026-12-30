package com.flpv.inbound.util;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class Particles {
   private Particles() {
   }

   public static void burst(
      Level var0, ParticleOptions var1, double var2, double var4, double var6, double var8, double var10, double var12, double var14, int var16
   ) {
      if (!(var1 instanceof BlockParticleOption) && var0.isClientSide) {
         RandomSource var17 = var0.random;
         if (var16 == 0) {
            var0.addAlwaysVisibleParticle(var1, true, var2, var4, var6, var8 * var14, var10 * var14, var12 * var14);
         } else {
            for (int var18 = 0; var18 < var16; var18++) {
               double var19 = var17.nextGaussian() * var8;
               double var21 = var17.nextGaussian() * var10;
               double var23 = var17.nextGaussian() * var12;
               double var25 = var17.nextGaussian() * var14;
               double var27 = var17.nextGaussian() * var14;
               double var29 = var17.nextGaussian() * var14;
               var0.addAlwaysVisibleParticle(var1, true, var2 + var19, var4 + var21, var6 + var23, var25, var27, var29);
            }
         }
      }
   }

   public static void burst(Level var0, ParticleOptions var1, Vec3 var2, double var3, double var5, double var7, double var9, int var11) {
      if (!(var1 instanceof BlockParticleOption)) {
         burst(var0, var1, var2.x, var2.y, var2.z, var3, var5, var7, var9, var11);
      }
   }
}
