package com.flpv.inbound.util;

public final class Stability {
   public static final double A = 0.0;
   public static final double B = 1.0;
   public static final double C = 2.0;
   public static final double D = 3.0;
   public static final double E = 4.0;
   public static final double F = 5.0;
   public static final double STANDARD_N = Math.sqrt(1.1087523720111912E-4);
   private static final double[] SIGMA_Y = new double[]{0.22, 0.16, 0.11, 0.08, 0.06, 0.04};
   private static final double[] WIND = new double[]{1.0, 2.5, 4.0, 5.5, 7.0};
   private static final double[] STRONG = new double[]{0.0, 0.5, 1.0, 2.0, 2.0};
   private static final double[] MODERATE = new double[]{0.5, 1.0, 1.5, 2.5, 3.0};
   private static final double[] SLIGHT = new double[]{1.0, 2.0, 2.0, 3.0, 3.0};
   private static final double[] NIGHT = new double[]{5.0, 5.0, 4.0, 3.0, 3.0};
   private static final double[] BRUNT = new double[]{STANDARD_N, STANDARD_N, STANDARD_N, STANDARD_N, 0.02, 0.03};
   private static final double[] ALPHA = new double[]{0.07, 0.07, 0.1, 0.15, 0.35, 0.55};

   private Stability() {
   }

   public static double of(double var0, double var2, double var4) {
      double var6 = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, var2))));
      double var8 = column(NIGHT, var0);
      double var10 = column(SLIGHT, var0);
      double var12 = column(MODERATE, var0);
      double var14;
      if (var6 <= 0.0) {
         var14 = var8;
      } else if (var6 < 15.0) {
         var14 = lerp(var8, var10, var6 / 15.0);
      } else if (var6 < 35.0) {
         var14 = var10;
      } else if (var6 < 47.5) {
         var14 = lerp(var10, var12, (var6 - 35.0) / 12.5);
      } else if (var6 < 60.0) {
         var14 = lerp(var12, column(STRONG, var0), (var6 - 47.5) / 12.5);
      } else {
         var14 = column(STRONG, var0);
      }

      return lerp(var14, 3.0, Math.max(0.0, Math.min(1.0, var4)));
   }

   public static double sigmaY(double var0, double var2) {
      return between(SIGMA_Y, var0) * var2 / Math.sqrt(1.0 + 1.0E-4 * var2);
   }

   public static double sigmaZ(double var0, double var2) {
      var0 = Math.max(0.0, Math.min(5.0, var0));
      int var4 = (int)Math.min(4.0, Math.floor(var0));
      double var5 = var0 - var4;
      double var7 = sigmaZ(var4, var2);
      return var5 == 0.0 ? var7 : var7 + (sigmaZ(var4 + 1, var2) - var7) * var5;
   }

   private static double sigmaZ(int var0, double var1) {
      return switch (var0) {
         case 0 -> 0.2 * var1;
         case 1 -> 0.12 * var1;
         case 2 -> 0.08 * var1 / Math.sqrt(1.0 + 2.0E-4 * var1);
         case 3 -> 0.06 * var1 / Math.sqrt(1.0 + 0.0015 * var1);
         case 4 -> 0.03 * var1 / (1.0 + 3.0E-4 * var1);
         default -> 0.016 * var1 / (1.0 + 3.0E-4 * var1);
      };
   }

   public static double brunt(double var0) {
      return between(BRUNT, var0);
   }

   public static double alpha(double var0) {
      return between(ALPHA, var0);
   }

   private static double between(double[] var0, double var1) {
      var1 = Math.max(0.0, Math.min(5.0, var1));
      int var3 = (int)Math.min(4.0, Math.floor(var1));
      return var0[var3] + (var0[var3 + 1] - var0[var3]) * (var1 - var3);
   }

   private static double column(double[] var0, double var1) {
      if (var1 <= WIND[0]) {
         return var0[0];
      } else {
         for (int var3 = 1; var3 < WIND.length; var3++) {
            if (var1 <= WIND[var3]) {
               return lerp(var0[var3 - 1], var0[var3], (var1 - WIND[var3 - 1]) / (WIND[var3] - WIND[var3 - 1]));
            }
         }

         return var0[WIND.length - 1];
      }
   }

   private static double lerp(double var0, double var2, double var4) {
      return var0 + (var2 - var0) * var4;
   }
}
