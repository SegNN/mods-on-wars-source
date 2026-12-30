package com.flpv.inbound.client.fx.smoke;

public final class WallJet {
   public static final double SPREAD = 0.08795180722891566;
   public static final int DIRECTIONS = 32;
   static final double GRAZING = 0.001;

   private WallJet() {
   }

   public static double share(double var0, double var2) {
      double var4 = Math.min(0.999, Math.sqrt(Math.max(0.0, 1.0 - var0 * var0)));
      double var6 = 1.0 - var4 * var4;
      double var8 = 1.0 - var4 * Math.cos(var2);
      return var6 * Math.sqrt(var6) / ((Math.PI * 2) * var8 * var8);
   }

   public static double[] azimuths(double var0, int var2) {
      double var3 = Math.min(0.999, Math.sqrt(Math.max(0.0, 1.0 - var0 * var0)));
      double[] var5 = new double[var2];
      double var6 = Math.sqrt((1.0 + var3) / (1.0 - var3));

      for (int var8 = 0; var8 < var2; var8++) {
         double var9 = (Math.PI * 2) * (var8 + 0.5) / var2 - Math.PI;
         double var11 = Math.signum(var9) * Math.PI;

         for (int var13 = 0; var13 < 50; var13++) {
            double var14 = var11 - var3 * Math.sin(var11) - var9;
            double var16 = 1.0 - var3 * Math.cos(var11);
            double var18 = var14 / var16;
            var11 -= var18;
            if (Math.abs(var18) < 1.0E-13) {
               break;
            }
         }

         double var20 = 2.0 * Math.atan(var6 * Math.tan(var11 / 2.0));
         var5[var8] = var20 + Math.PI;
      }

      return var5;
   }

   public static double reach(double var0, double var2, double var4, double var6) {
      if (!(var0 <= 0.0) && !(var2 <= 0.0)) {
         double var8 = Math.pow(Math.pow(var4, 4.0) + 12.0 * var2 / 0.10774096385542169, 0.25);
         if (var6 > 0.0) {
            var8 = Math.min(var8, Math.max(var4, Math.cbrt(3.0 * var0 / (0.10774096385542169 * var6))));
         }

         return var8;
      } else {
         return var4;
      }
   }
}
