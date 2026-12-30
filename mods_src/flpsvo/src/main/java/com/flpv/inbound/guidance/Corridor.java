package com.flpv.inbound.guidance;

import com.flpv.inbound.util.GridWalk;
import com.flpv.inbound.util.Relief;

public final class Corridor {
   static final double LANE = 0.9;

   private Corridor() {
   }

   public static double highest(double[] var0, double var1, Corridor.Climb var3, Relief var4) {
      double[] var5 = new double[]{Double.NEGATIVE_INFINITY};
      int var6 = Math.max(1, (int)Math.ceil(2.0 * var1 / 0.9));
      double var7 = 0.0;

      for (byte var9 = 0; var9 == 0 || var9 + 3 < var0.length; var9 += 2) {
         double var10 = var0[var9];
         double var12 = var0[var9 + 1];
         double var14 = var9 + 3 < var0.length ? var0[var9 + 2] : var10;
         double var16 = var9 + 3 < var0.length ? var0[var9 + 3] : var12;
         double var18 = var14 - var10;
         double var20 = var16 - var12;
         double var22 = Math.hypot(var18, var20);
         boolean var24 = var22 < 1.0E-9;
         if (var24) {
            var12 -= var1;
            var16 += var1;
            var18 = 0.0;
            var20 = 1.0;
            var22 = 1.0;
         }

         double var25 = var18 / var22;
         double var27 = var20 / var22;
         double var29 = -var27;
         double var31 = var25;
         double var33 = var12;
         double var35 = var7;
         GridWalk.Visitor var37 = (var14x, var15) -> {
            double var16x = var24 ? 0.0 : Math.max(0.0, var35 + (var14x + 0.5 - var10) * var25 + (var15 + 0.5 - var33) * var27);
            var5[0] = Math.max(var5[0], var4.at(var14x, var15) - var3.gain(var16x));
            return true;
         };

         for (int var38 = 0; var38 <= var6; var38++) {
            double var39 = -var1 + 2.0 * var1 * var38 / var6;
            GridWalk.walk(var10 + var29 * var39, var12 + var31 * var39, var14 + var29 * var39, var16 + var31 * var39, 1.0, var37);
         }

         if (!var24) {
            var7 += var22;
         }
      }

      return var5[0];
   }

   public record Climb(double reaction, double gradient) {
      public static final Corridor.Climb NONE = new Corridor.Climb(0.0, 0.0);

      public double gain(double var1) {
         return this.gradient * Math.max(0.0, var1 - this.reaction);
      }
   }
}
