package com.flpv.inbound.nuclear.model;

public final class BlackBody {
   public static final double SUN_DISK = 46200.0;
   static final double SUN_K = 5800.0;
   private static final double FROM_NM = 380.0;
   private static final double TO_NM = 780.0;
   private static final double STEP_NM = 2.0;
   private static final double C2 = 0.014388;
   private static final double[][] TO_RGB = new double[][]{{3.2406, -1.5372, -0.4986}, {-0.9689, 1.8758, 0.0415}, {0.0557, -0.204, 1.057}};
   private static final double SUN_Y = xyz(5800.0)[1];

   private BlackBody() {
   }

   public static void light(double var0, double[] var2) {
      double[] var3 = xyz(var0);
      double var4 = 46200.0 / SUN_Y;

      for (int var6 = 0; var6 < 3; var6++) {
         double var7 = TO_RGB[var6][0] * var3[0] + TO_RGB[var6][1] * var3[1] + TO_RGB[var6][2] * var3[2];
         var2[var6] = Math.max(0.0, var7) * var4;
      }

      var2[3] = var3[1] * var4;
   }

   public static double luminance(double var0) {
      return xyz(var0)[1] * 46200.0 / SUN_Y;
   }

   private static double[] xyz(double var0) {
      double var2 = 0.0;
      double var4 = 0.0;
      double var6 = 0.0;

      for (double var8 = 380.0; var8 <= 780.000000001; var8 += 2.0) {
         double var10 = var8 * 1.0E-9;
         double var12 = 1.0 / (Math.pow(var10, 5.0) * Math.expm1(0.014388 / (var10 * var0)));
         var2 += var12 * (1.056 * lobe(var8, 599.8, 37.9, 31.0) + 0.362 * lobe(var8, 442.0, 16.0, 26.7) - 0.065 * lobe(var8, 501.1, 20.4, 26.2));
         var4 += var12 * (0.821 * lobe(var8, 568.8, 46.9, 40.5) + 0.286 * lobe(var8, 530.9, 16.3, 31.1));
         var6 += var12 * (1.217 * lobe(var8, 437.0, 11.8, 36.0) + 0.681 * lobe(var8, 459.0, 26.0, 13.8));
      }

      return new double[]{var2, var4, var6};
   }

   private static double lobe(double var0, double var2, double var4, double var6) {
      double var8 = var0 < var2 ? var4 : var6;
      double var10 = (var0 - var2) / var8;
      return Math.exp(-0.5 * var10 * var10);
   }
}
