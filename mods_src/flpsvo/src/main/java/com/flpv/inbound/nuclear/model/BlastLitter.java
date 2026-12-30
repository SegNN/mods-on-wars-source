package com.flpv.inbound.nuclear.model;

public final class BlastLitter {
   public static final double COVER_DUST_SETTLE = DustModel.SETTLE[3];
   static final double NEAREST_M = 0.06;
   static final int STEPS = 32;
   static final double G = 9.81;

   private BlastLitter() {
   }

   public static double friction(double var0, double var2) {
      return DustModel.friction(BlastModel.windSpeed(var0) * Math.sqrt(Math.max(0.0, var2)), 0.06);
   }

   public static boolean tears(double var0, double var2, double var4) {
      return friction(var0, var2) > var4;
   }

   public static boolean tearsCover(double var0, double var2) {
      return tears(var0, var2, DustModel.Surface.COVERED.threshold());
   }

   public static double kick(double var0, double var2, double var4) {
      if (var0 > 0.0 && var2 > 0.0 && var4 > 0.0) {
         double var6 = 9.81 / (var4 * var4);
         double var8 = var2 / 32.0;
         double var10 = 0.0;

         for (int var12 = 0; var12 < 32; var12++) {
            double var13 = (var12 + 0.5) / 32.0;
            double var15 = var0 * (1.0 - var13) * Math.exp(-var13);
            double var17 = var15 - var10;
            var10 = var15 - var17 / (1.0 + var6 * Math.abs(var17) * var8);
         }

         return var10;
      } else {
         return 0.0;
      }
   }
}
