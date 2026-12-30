package com.flpv.convoy.drive;

public final class SpeedProfile {
   private SpeedProfile() {
   }

   public static double cornerSpeed(double var0, double var2, double var4, double var6) {
      double var8 = Math.abs(var0);
      return var8 < 1.0E-4 ? var6 : Math.min(var6, Math.max(var4, Math.sqrt(var2 / var8)));
   }

   public static double target(SplinePath var0, double var1, double var3, double var5, double var7, double var9, double var11, double var13) {
      double var17 = var0.length() - var1;
      double var15 = Math.min(var5, Math.sqrt(2.0 * var9 * Math.max(0.0, var17 - var13)));
      double var19 = var3 * var3 / (2.0 * var9) + 15.0;
      double var21 = var0.step();

      for (int var23 = (int)Math.floor(var1 / var21); var23 < var0.samples(); var23++) {
         double var24 = var23 * var21 - var1;
         if (var24 > var19) {
            break;
         }

         if (var24 < 0.0) {
            var24 = 0.0;
         }

         double var26 = Math.abs(var0.curvatureAt(var23));
         if (!(var26 < 1.0E-4)) {
            double var28 = Math.max(var11, Math.sqrt(var7 / var26));
            double var30 = Math.sqrt(var28 * var28 + 2.0 * var9 * var24);
            if (var30 < var15) {
               var15 = var30;
            }
         }
      }

      return var15;
   }
}
