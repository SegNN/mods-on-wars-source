package com.flpv.inbound.nuclear.model;

public final class FireballModel {
   private static final double SECOND_PEAK = 0.85;
   private static final double PULSE_EXP = 3.75;
   static final double LATE_GROWTH_CAP = 1.3;
   public static final double PEAK_K = 7700.0;
   public static final double AMBIENT_K = 288.0;
   static final double COOLING = 0.35;
   static final double HOTTEST_K = 30000.0;
   static final double BREAKAWAY = 1.3636363636363635;
   private static final int THERMAL_STEPS = 2000;
   private static final double[] THERMAL = thermalTable();

   private FireballModel() {
   }

   public static double maxRadius(double var0, boolean var2) {
      return (var2 ? 88 : 70) * Math.pow(var0, 0.4);
   }

   public static double firstMinimumSeconds(double var0) {
      return 0.0025 * Math.sqrt(var0);
   }

   public static double breakawaySeconds(double var0) {
      return firstMinimumSeconds(var0) * 1.3636363636363635;
   }

   public static double unmasked(double var0, double var2) {
      double var4 = firstMinimumSeconds(var2);
      double var6 = breakawaySeconds(var2);
      return Solve.clamp((var0 - var4) / (var6 - var4), 0.0, 1.0);
   }

   public static double secondMaximumSeconds(double var0) {
      return 0.032 * Math.sqrt(var0);
   }

   public static double pulseSeconds(double var0) {
      return 10.0 * secondMaximumSeconds(var0);
   }

   private static double[] thermalTable() {
      double[] var0 = new double[2001];
      double var1 = 0.005;
      double var3 = 0.0;

      for (int var5 = 1; var5 <= 2000; var5++) {
         double var6 = second(var5 * var1);
         var0[var5] = var0[var5 - 1] + (var3 + var6) * var1 / 2.0;
         var3 = var6;
      }

      for (int var8 = 1; var8 <= 2000; var8++) {
         var0[var8] /= var0[2000];
      }

      return var0;
   }

   private static double second(double var0) {
      return 1.875 * var0 * var0 / (1.0 + 0.875 * Math.pow(var0, 3.75));
   }

   public static double thermalFraction(double var0) {
      if (var0 <= 0.0) {
         return 0.0;
      } else if (var0 >= 10.0) {
         return 1.0;
      } else {
         double var2 = var0 / 10.0 * 2000.0;
         int var4 = (int)var2;
         return THERMAL[var4] + (THERMAL[var4 + 1] - THERMAL[var4]) * (var2 - var4);
      }
   }

   public static double thermalTau(double var0) {
      if (var0 <= 0.0) {
         return 0.0;
      } else if (var0 >= 1.0) {
         return 10.0;
      } else {
         int var2 = 0;
         int var3 = 2000;

         while (var3 - var2 > 1) {
            int var4 = var2 + var3 >>> 1;
            if (THERMAL[var4] < var0) {
               var2 = var4;
            } else {
               var3 = var4;
            }
         }

         double var6 = THERMAL[var3] - THERMAL[var2];
         return 10.0 * (var2 + (var6 <= 0.0 ? 0.0 : (var0 - THERMAL[var2]) / var6)) / 2000.0;
      }
   }

   public static double brightness(double var0, double var2) {
      if (var0 <= 0.0) {
         return 0.0;
      } else {
         double var4 = firstMinimumSeconds(var2);
         double var6 = (1.0 - Math.exp(-var0 / (var4 * 0.001))) * Math.exp(-var0 / (var4 / 3.0));
         double var8 = var0 / secondMaximumSeconds(var2);
         double var10 = 1.875 * var8 * var8 / (1.0 + 0.875 * Math.pow(var8, 3.75));
         return Math.min(1.0, var6 + 0.85 * var10);
      }
   }

   public static double radius(double var0, double var2, boolean var4) {
      if (var0 <= 0.0) {
         return 0.0;
      } else {
         double var5 = maxRadius(var2, var4);
         double var7 = secondMaximumSeconds(var2);
         return var0 <= var7 ? var5 * Math.pow(var0 / var7, 0.4) : var5 * Math.min(1.3, 1.0 + 0.1 * Math.log(var0 / var7));
      }
   }

   public static double temperature(double var0, double var2) {
      if (var0 <= 0.0) {
         return 288.0;
      } else {
         double var4 = secondMaximumSeconds(var2);
         if (var0 >= var4) {
            return 288.0 + 7412.0 * Math.pow(var0 / var4, -0.35);
         } else {
            double var6 = 7700.0 * Math.pow(brightness(var0, var2) / brightness(var4, var2), 0.25) * Math.pow(var4 / var0, 0.2);
            return Solve.clamp(var6, 288.0, 30000.0);
         }
      }
   }

   public static double groundRadius(double var0, double var2, double var4, boolean var6) {
      if (var0 <= 0.0) {
         return 0.0;
      } else {
         double var7 = radius(var0, var4, var6);
         double var9 = centreHeight(var0, Math.max(0.0, var2), var4, var6);
         return Math.sqrt(Math.max(0.0, var7 * var7 - var9 * var9));
      }
   }

   public static double riseSpeed(double var0, boolean var2) {
      return CloudModel.riseSpeed(0.0, 0.0, var0, var2);
   }

   public static double centreHeight(double var0, double var2, double var4, boolean var6) {
      return var0 <= 0.0 ? var2 : var2 + CloudModel.top(var0, var2, var4, var6) - CloudModel.top(0.0, var2, var4, var6);
   }

   public static double surfaceRise(double var0, double var2, double var4, boolean var6) {
      double var7 = secondMaximumSeconds(var4);
      return var0 <= var7 ? 0.0 : (centreHeight(var0, var2, var4, var6) - centreHeight(var7, var2, var4, var6)) / maxRadius(var4, var6);
   }
}
