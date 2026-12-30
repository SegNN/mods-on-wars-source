package com.flpv.inbound.nuclear.model;

public final class BlastModel {
   public static final double P0 = 101.325;
   public static final double SOUND_SPEED = 343.0;
   public static final double KPA_PER_PSI = 6.895;
   private static final double GROUND_REFLECTION = 1.8;

   private BlastModel() {
   }

   public static double surfaceOverpressureKpa(double var0, double var2) {
      return kinneyGraham(var0, var2 * 1.8);
   }

   public static double freeAirOverpressureKpa(double var0, double var2) {
      return kinneyGraham(var0, var2);
   }

   public static double overpressureKpa(double var0, double var2, boolean var4) {
      return var4 ? surfaceOverpressureKpa(var0, var2) : freeAirOverpressureKpa(var0, var2);
   }

   public static double chemicalPhaseSeconds(double var0, double var2, boolean var4) {
      double var5 = Math.cbrt(Math.max(1.0E-9, var4 ? var2 * 1.8 : var2));
      double var7 = Math.max(1.0E-6, var0 / var5);
      double var9 = var7 / 0.02;
      double var11 = var7 / 0.74;
      return 0.001
         * var5
         * 980.0
         * (1.0 + Math.pow(var7 / 0.54, 10.0))
         / ((1.0 + var9 * var9 * var9) * (1.0 + Math.pow(var11, 6.0)) * Math.sqrt(1.0 + var7 / 6.9 * (var7 / 6.9)));
   }

   public static double chemicalImpulse(double var0, double var2, boolean var4) {
      double var5 = Math.cbrt(Math.max(1.0E-9, var4 ? var2 * 1.8 : var2));
      double var7 = Math.max(0.001, var0 / var5);
      double var9 = var7 / 0.23;
      double var11 = var7 / 1.55;
      return 100.0 * var5 * 0.067 * Math.sqrt(1.0 + var9 * var9 * var9 * var9) / (var7 * var7 * Math.cbrt(1.0 + var11 * var11 * var11));
   }

   public static double rangeForSurfaceOverpressure(double var0, double var2) {
      return !(var2 <= 0.0) && !(var0 >= surfaceOverpressureKpa(0.0, var2))
         ? Solve.decreasingRoot(var2x -> surfaceOverpressureKpa(var2x, var2), var0, 0.001, 1.0E8)
         : 0.0;
   }

   private static double kinneyGraham(double var0, double var2) {
      double var4 = Math.max(0.0, var0) / Math.cbrt(var2);
      double var6 = var4 / 4.5;
      double var8 = var4 / 0.048;
      double var10 = var4 / 0.32;
      double var12 = var4 / 1.35;
      return 81870.6 * (1.0 + var6 * var6) / Math.sqrt((1.0 + var8 * var8) * (1.0 + var10 * var10) * (1.0 + var12 * var12));
   }

   public static double psi(double var0) {
      return var0 / 6.895;
   }

   public static double kpa(double var0) {
      return var0 * 6.895;
   }

   public static double dynamicPressureKpa(double var0) {
      return 2.5 * var0 * var0 / (709.275 + var0);
   }

   public static double frontSpeed(double var0) {
      return 343.0 * Math.sqrt(1.0 + 6.0 * Math.max(0.0, var0) / 709.275);
   }

   public static double chemicalArrivalSeconds(double var0, double var2, boolean var4) {
      if (!(var0 > 0.0)) {
         return 0.0;
      } else {
         double var5 = var0 / 64.0;
         double var7 = 0.0;

         for (int var9 = 0; var9 < 64; var9++) {
            var7 += var5 / frontSpeed(overpressureKpa((var9 + 0.5) * var5, var2, var4));
         }

         return var7;
      }
   }

   public static double windSpeed(double var0) {
      double var2 = Math.max(0.0, var0) / 101.325;
      return 1715.0 * var2 / 7.0 / Math.sqrt(1.0 + 6.0 * var2 / 7.0);
   }

   public static double positivePhaseSeconds(double var0, double var2) {
      double var4 = Math.cbrt(1.8 * Math.max(1.0E-6, var2));
      double var6 = Math.max(35.0, var0 / var4);
      double var8 = var6 / 100.0;
      double var10 = var6 / 285.0;
      return var4
         * 0.18
         * Math.sqrt(1.0 + var8 * var8 * var8)
         / (Math.sqrt(1.0 + var6 / 40.0) * Math.pow(1.0 + Math.pow(var10, 5.0), 0.16666666666666666) * Math.pow(1.0 + var6 / 50000.0, 0.16666666666666666));
   }
}
