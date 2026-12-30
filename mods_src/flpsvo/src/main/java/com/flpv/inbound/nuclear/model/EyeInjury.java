package com.flpv.inbound.nuclear.model;

public final class EyeInjury {
   private static final double[] YIELDS = new double[]{1.0, 10.0, 100.0, 1000.0, 10000.0};
   private static final double[] FLASH_DAY_MI = new double[]{5.7, 12.7, 19.8, 15.1, 27.8};
   private static final double[] FLASH_NIGHT_MI = new double[]{40.3, 60.0, 67.0, 53.7, 74.0};
   private static final double[] RETINA_DAY_MI = new double[]{11.0, 18.5, 23.9, 32.7, 54.9};
   private static final double[] RETINA_NIGHT_MI = new double[]{19.3, 30.5, 42.7, 56.5, 84.0};
   private static final double MILE_M = 1609.344;
   private static final double FIGURE_HOB_M = 3048.0;
   private static final double FIGURE_VISIBILITY = 20000.0;
   public static final double EDGE_S = 10.0;
   public static final double FULL_DAY_S = 60.0;
   public static final double FULL_NIGHT_S = 600.0;
   public static final double FULL_BLEACH_TD_S = 1.5E7;
   private static final double GROUND_ALBEDO = 0.2;
   private static final double LUMENS_PER_WATT = 93.0;
   private static final double NIGHT_DARKEN = 11.0;
   private static final double PUPIL_DAY_MM = 3.0;
   private static final double PUPIL_NIGHT_MM = 7.0;

   private EyeInjury() {
   }

   public static double darkness(int var0) {
      return clamp((15 - var0) / 11.0);
   }

   public static double dazzleSeconds(double var0, double var2, double var4) {
      if (var0 <= 0.0) {
         return 0.0;
      } else {
         double var6 = edgeFluence(var2, var4);
         double var8 = Math.max(var6 * 1.01, fullBleachFluence(var4));
         double var10 = mixLog(60.0, 600.0, var4);
         double var12 = 10.0 + (var10 - 10.0) * Math.log(var0 / var6) / Math.log(var8 / var6);
         return Math.max(0.0, Math.min(var10, var12));
      }
   }

   static double edgeFluence(double var0, double var2) {
      double var4 = fluenceAt(FLASH_DAY_MI, var0);
      double var6 = fluenceAt(FLASH_NIGHT_MI, var0);
      return Math.exp(Math.log(var4) + (Math.log(var6) - Math.log(var4)) * clamp(var2));
   }

   static double fullBleachFluence(double var0) {
      double var2 = 3.0 + 4.0 * clamp(var0);
      double var4 = Math.PI * var2 * var2 / 4.0;
      double var6 = 247716.39286549433 * var4;
      return 1.5E7 / var6;
   }

   public static double retinaRange(double var0, double var2, double var4) {
      double var6 = slant(at(RETINA_DAY_MI, var0));
      double var8 = slant(at(RETINA_NIGHT_MI, var0));
      return (var6 + (var8 - var6) * clamp(var2)) * var4 / 20000.0;
   }

   private static double fluenceAt(double[] var0, double var1) {
      return ThermalModel.fluenceCalPerCm2(slant(at(var0, var1)), var1, false, 20000.0);
   }

   private static double slant(double var0) {
      return Math.hypot(var0, 3048.0);
   }

   private static double at(double[] var0, double var1) {
      double var3 = Math.log10(Math.max(YIELDS[0], Math.min(YIELDS[YIELDS.length - 1], var1)));
      int var5 = Math.min(YIELDS.length - 2, (int)Math.floor(var3));
      double var6 = var3 - var5;
      return (var0[var5] + (var0[var5 + 1] - var0[var5]) * var6) * 1609.344;
   }

   private static double mixLog(double var0, double var2, double var4) {
      return Math.exp(Math.log(var0) + (Math.log(var2) - Math.log(var0)) * clamp(var4));
   }

   private static double clamp(double var0) {
      return Math.max(0.0, Math.min(1.0, var0));
   }
}
