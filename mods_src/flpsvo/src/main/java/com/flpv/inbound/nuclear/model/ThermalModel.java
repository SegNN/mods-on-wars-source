package com.flpv.inbound.nuclear.model;

public final class ThermalModel {
   public static final double BURN_1 = 3.0;
   public static final double BURN_2 = 5.0;
   public static final double BURN_3 = 8.0;
   public static final double IGNITE = 5.0;
   public static final double IGNITE_ALL = 20.0;
   public static final double VISIBILITY_CLEAR = 20000.0;
   public static final double VISIBILITY_RAIN = 5000.0;
   public static final double VISIBILITY_THUNDER = 1000.0;
   private static final double TRANSMITTANCE_POWER = 0.544;

   private ThermalModel() {
   }

   public static double fluenceCalPerCm2(double var0, double var2, boolean var4, double var5) {
      double var7 = Math.max(var0, 1.0);
      double var9 = var4 ? 0.18 : 0.35;
      double var11 = 100.0 * var7;
      return var9 * var2 * 1.0E12 * transmittance(var7, var5) / ((Math.PI * 4) * var11 * var11);
   }

   public static double transmittance(double var0, double var2) {
      return Math.exp(-Math.pow(Math.max(var0, 0.0) / var2, 0.544));
   }

   public static double rangeForFluence(double var0, double var2, boolean var4, double var5) {
      return Solve.decreasingRoot(var5x -> fluenceCalPerCm2(var5x, var2, var4, var5), var0, 1.0, 1.0E8);
   }
}
