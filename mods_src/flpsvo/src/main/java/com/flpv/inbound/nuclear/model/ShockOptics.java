package com.flpv.inbound.nuclear.model;

public final class ShockOptics {
   public static final double DECAY_SHARE = 0.43;

   private ShockOptics() {
   }

   public static double indexJump(double var0, double var2) {
      return var2 * (HobBlast.densityRatio(1000.0 * Math.max(0.0, var0)) - 1.0);
   }

   public static double path(double var0, double var2, double var4, double var6) {
      double var8 = 2.0 * var2 * var4;
      double var10 = Math.max((var2 - var0) * (var2 + var0), 0.0) / var8;
      return var6 * Math.sqrt(var8) * dawson(Math.sqrt(var10));
   }

   public static double bend(double var0, double var2, double var4, double var6, double var8) {
      double var10 = Math.max(var0 - 0.5 * var8, 0.0);
      double var12 = var0 + 0.5 * var8;
      double var14 = (path(var10, var2, var4, var6) - path(var12, var2, var4, var6)) / Math.max(var12 - var10, 1.0E-6);
      double var16 = Math.sqrt(2.0 * var6);
      return Math.max(-var16, Math.min(var16, var14));
   }

   public static double most(double var0, double var2, double var4, double var6) {
      double var8 = Math.max(var6 * Math.max(var4, 0.001), 1.0E-6);
      return 2.0 * Math.min(Math.sqrt(2.0 * var2), var2 * Math.sqrt(2.0 * var0 / var8));
   }

   public static double dawson(double var0) {
      if (var0 > 10.0) {
         return 0.5 / var0 * (1.0 + 0.5 / (var0 * var0) + 0.75 / (var0 * var0 * var0 * var0));
      } else {
         double var2 = var0 * var0;
         double var4 = 1.0 + var2 * (0.1049934947 + var2 * (0.0424060604 + var2 * (0.0072644182 + var2 * (5.064034E-4 + var2 * 1.789971E-4))));
         double var6 = 1.0
            + var2 * (0.7715471019 + var2 * (0.2909738639 + var2 * (0.0694555761 + var2 * (0.0140005442 + var2 * (8.327945E-4 + var2 * 3.579942E-4)))));
         return var0 * var4 / var6;
      }
   }
}
