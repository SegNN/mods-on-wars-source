package com.flpv.inbound.client.fx;

import com.flpv.inbound.client.far.Sight;

public final class FlashFalloff {
   static final float PEAK = 0.85F;
   static final float AMBIENT = 0.5F;
   static final float OCCLUDED = 0.35F;
   static final double DAYLIGHT = 0.08;

   private FlashFalloff() {
   }

   public static float daylight(double var0) {
      return (float)Math.min(1.0, 0.08 * Sight.adapted(1.0, var0));
   }

   public static float strength(double var0, double var2, double var4, double var6, boolean var8) {
      if (var0 >= var4) {
         return 0.0F;
      } else {
         double var9 = Math.min(1.0, var2 / Math.max(var0, 1.0E-6));
         double var11 = var0 / var4;
         double var13 = 1.0 - var11 * var11 * var11 * var11;
         double var15 = Math.max(0.0, var6);
         double var17 = var8 ? 0.5 + 0.5 * var15 * var15 : 0.35F;
         if (var8 && var0 < var2) {
            var17 += (1.0 - var17) * (1.0 - var0 / var2);
         }

         return (float)(0.85F * var9 * var13 * var17);
      }
   }
}
