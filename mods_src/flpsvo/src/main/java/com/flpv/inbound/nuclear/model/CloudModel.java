package com.flpv.inbound.nuclear.model;

public final class CloudModel {
   private static final double[] TOP_Y = new double[]{1.0, 15.0, 1000.0, 10000.0};
   private static final double[] TOP_M = new double[]{5660.0, 9840.0, 21500.0, 30000.0};
   private static final double[] TAU_S = new double[]{227.0, 121.0, 144.0, 144.0};
   private static final double CAP_RADIUS_15KT = 2000.0;
   private static final double CAP_RADIUS_EXP = 0.38;
   private static final double CAP_BOTTOM = 0.6;
   private static final double WILSON_HUMIDITY = 0.3;

   private CloudModel() {
   }

   public static double stabilizedTop(double var0) {
      return Math.exp(logLine(var0, TOP_M, true));
   }

   public static double capRadius(double var0) {
      return 2000.0 * Math.pow(var0 / 15.0, 0.38);
   }

   public static double stabilizationSeconds(double var0) {
      return 3.0 * riseTau(var0);
   }

   public static double top(double var0, double var2, double var4, boolean var6) {
      double var7 = start(var2, var4, var6);
      double var9 = end(var2, var4, var6);
      return var7 + (var9 - var7) * (1.0 - Math.exp(-Math.max(0.0, var0) / riseTau(var4)));
   }

   public static double riseSpeed(double var0, double var2, double var4, boolean var6) {
      double var7 = start(var2, var4, var6);
      double var9 = end(var2, var4, var6);
      double var11 = riseTau(var4);
      return (var9 - var7) / var11 * Math.exp(-Math.max(0.0, var0) / var11);
   }

   public static double capBottom(double var0, double var2, double var4, boolean var6) {
      double var7 = Math.max(0.0, var2);
      return var7 + 0.6 * (top(var0, var2, var4, var6) - var7);
   }

   public static boolean wilsonCloud(double var0) {
      return var0 >= 0.3;
   }

   static double riseTau(double var0) {
      return Math.exp(logLine(var0, TAU_S, false));
   }

   static double start(double var0, double var2, boolean var4) {
      return Math.max(0.0, var0) + 1.3 * FireballModel.maxRadius(var2, var4);
   }

   static double end(double var0, double var2, boolean var4) {
      return Math.max(start(var0, var2, var4), Math.max(0.0, var0) + stabilizedTop(var2));
   }

   private static double logLine(double var0, double[] var2, boolean var3) {
      double var4 = Math.log(Math.max(var0, 0.001));
      if (!var3) {
         var4 = Solve.clamp(var4, Math.log(TOP_Y[0]), Math.log(TOP_Y[TOP_Y.length - 1]));
      }

      int var6 = 1;

      while (var6 < TOP_Y.length - 1 && var4 > Math.log(TOP_Y[var6])) {
         var6++;
      }

      double var7 = Math.log(TOP_Y[var6 - 1]);
      double var9 = Math.log(TOP_Y[var6]);
      double var11 = Math.log(var2[var6 - 1]);
      double var13 = Math.log(var2[var6]);
      return var11 + (var4 - var7) * (var13 - var11) / (var9 - var7);
   }
}
