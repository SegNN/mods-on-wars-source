package com.flpv.inbound.client.fx.plume;

public final class Contrail {
   static final double CP_AIR = 1004.0;
   static final double EPSILON = 0.622;
   static final double R_VAPOUR = 461.5;
   private static final double C = 273.15;

   private Contrail() {
   }

   public static double slope(Motor var0, double var1) {
      return var0.water() * 1004.0 * var1 / (0.622 * var0.heat() * (1.0 - var0.efficiency()));
   }

   public static double thresholdSaturated(double var0) {
      if (var0 <= 0.053) {
         return 0.0;
      } else {
         double var2 = Math.log(var0 - 0.053);
         return 226.68999999999997 + 9.43 * var2 + 0.72 * var2 * var2;
      }
   }

   public static double threshold(double var0, double var2) {
      double var4 = thresholdSaturated(var0);
      if (!(var4 <= 0.0) && !(var2 >= 1.0)) {
         double var6 = var4;
         double var8 = var4 - 80.0;
         double var10 = waterSaturation(var4);

         for (int var12 = 0; var12 < 60; var12++) {
            double var13 = (var6 + var8) / 2.0;
            double var15 = var10 - var2 * waterSaturation(var13) - var0 * (var4 - var13);
            if (var15 > 0.0) {
               var6 = var13;
            } else {
               var8 = var13;
            }
         }

         return var8;
      } else {
         return var4;
      }
   }

   public static boolean forms(Motor var0, double var1, double var3, double var5) {
      return var0.water() > 0.0 && var0.heat() > 0.0 && var1 < threshold(slope(var0, var3), var5);
   }

   public static double iceDeficit(double var0, double var2) {
      double var4 = iceSaturation(var0);
      double var6 = var2 * waterSaturation(var0);
      return (var4 - var6) / (461.5 * var0);
   }

   public static double dryAt(double var0, double var2) {
      return var2 <= 0.0 ? Double.POSITIVE_INFINITY : Math.sqrt(var0 / ((Math.PI * 2) * var2));
   }

   public static double waterSaturation(double var0) {
      double var2 = var0 - 273.15;
      return 611.2 * Math.exp(17.62 * var2 / (243.12 + var2));
   }

   public static double iceSaturation(double var0) {
      double var2 = var0 - 273.15;
      return 611.2 * Math.exp(22.46 * var2 / (272.62 + var2));
   }
}
