package com.flpv.inbound.nuclear.model;

public final class Fragility {
   public static final double TAIL = 2.5;
   private static final double[] A = new double[]{
      -39.69683028665376, 220.9460984245205, -275.9285104469687, 138.357751867269, -30.66479806614716, 2.506628277459239
   };
   private static final double[] B = new double[]{-54.47609879822406, 161.5858368580409, -155.6989798598866, 66.80131188771972, -13.28068155288572};
   private static final double[] C = new double[]{
      -0.007784894002430293, -0.3223964580411365, -2.400758277161838, -2.549671010115819, 4.374664141464968, 2.938163982699143
   };
   private static final double[] D = new double[]{0.007784695709041462, 0.3224671290700398, 2.445134137142996, 3.754408661907416};

   private Fragility() {
   }

   public static double probability(double var0, double var2, double var4) {
      return var0 <= 0.0 ? 0.0 : cdf(Math.log(var0 / var2) / var4);
   }

   public static boolean hit(double var0, double var2, double var4, double var6) {
      return var0 > 0.0 && Math.log(var0 / var2) + var4 * Math.max(-2.5, Math.min(2.5, var6)) >= 0.0;
   }

   public static boolean possible(double var0, double var2, double var4) {
      return var0 > 0.0 && Math.log(var0 / var2) + var4 * 2.5 >= 0.0;
   }

   public static double cdf(double var0) {
      if (var0 < -8.0) {
         return 0.0;
      } else if (var0 > 8.0) {
         return 1.0;
      } else {
         double var2 = 1.0 / (1.0 + 0.2316419 * Math.abs(var0));
         double var4 = var2 * (0.31938153 + var2 * (-0.356563782 + var2 * (1.781477937 + var2 * (-1.821255978 + var2 * 1.330274429))));
         double var6 = Math.exp(-0.5 * var0 * var0) / Math.sqrt(Math.PI * 2) * var4;
         return var0 >= 0.0 ? 1.0 - var6 : var6;
      }
   }

   public static double inverse(double var0) {
      if (var0 <= 0.0) {
         return Double.NEGATIVE_INFINITY;
      } else if (var0 >= 1.0) {
         return Double.POSITIVE_INFINITY;
      } else {
         double var2 = 0.02425;
         if (var0 < var2) {
            double var9 = Math.sqrt(-2.0 * Math.log(var0));
            return (((((C[0] * var9 + C[1]) * var9 + C[2]) * var9 + C[3]) * var9 + C[4]) * var9 + C[5])
               / ((((D[0] * var9 + D[1]) * var9 + D[2]) * var9 + D[3]) * var9 + 1.0);
         } else if (var0 > 1.0 - var2) {
            double var8 = Math.sqrt(-2.0 * Math.log(1.0 - var0));
            return -(((((C[0] * var8 + C[1]) * var8 + C[2]) * var8 + C[3]) * var8 + C[4]) * var8 + C[5])
               / ((((D[0] * var8 + D[1]) * var8 + D[2]) * var8 + D[3]) * var8 + 1.0);
         } else {
            double var4 = var0 - 0.5;
            double var6 = var4 * var4;
            return (((((A[0] * var6 + A[1]) * var6 + A[2]) * var6 + A[3]) * var6 + A[4]) * var6 + A[5])
               * var4
               / (((((B[0] * var6 + B[1]) * var6 + B[2]) * var6 + B[3]) * var6 + B[4]) * var6 + 1.0);
         }
      }
   }
}
