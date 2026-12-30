package com.flpv.inbound.client.nuclear;

public final class NukeExposure {
   public static final double KEY = 0.233;
   public static final double FOLLOW = 0.15;
   public static final double WHITE = 0.35;
   public static final double ADAPT_S = 0.2;
   public static final double ROLL_FROM = 0.15;
   public static final double ROLL_TO = 0.45;

   private NukeExposure() {
   }

   public static double gain(double var0, double var2) {
      double var4 = Math.pow(Math.max(var0, 0.0), 0.85) * Math.pow(Math.max(var2, 1.0E-9), 0.15) / 0.233;
      return 1.0 / Math.sqrt(1.0 + var4 * var4);
   }

   public static double filmShare(double var0) {
      double var2 = Math.max(0.0, Math.min(1.0, (var0 - 0.15) / 0.30000000000000004));
      return 1.0 - var2 * var2 * (3.0 - 2.0 * var2);
   }

   public static double film(double var0) {
      double var2 = Math.max(var0, 0.0);
      return Math.min(1.0, var2 * (2.51 * var2 + 0.03) / (var2 * (2.43 * var2 + 0.59) + 0.14));
   }

   public static double white(double var0) {
      return 0.35 * (1.0 - Math.exp(-Math.max(var0 - 1.0, 0.0)));
   }

   public static void screen(double var0, double var2, double var4, double var6, double[] var8) {
      double var9 = var0 * var6;
      double var11 = var2 * var6;
      double var13 = var4 * var6;
      double var15 = white(Math.max(var9, Math.max(var11, var13)));
      var8[0] = film(var9) + (1.0 - film(var9)) * var15;
      var8[1] = film(var11) + (1.0 - film(var11)) * var15;
      var8[2] = film(var13) + (1.0 - film(var13)) * var15;
   }

   public static void cap(double var0, double var2, double var4, double var6, double[] var8) {
      screen(var0, var2, var4, gain(0.2126 * var0 + 0.7152 * var2 + 0.0722 * var4, var6), var8);
   }

   public static double capShown(double var0, double var2, double var4, double var6) {
      double[] var8 = new double[3];
      cap(var0, var2, var4, var6, var8);
      return Math.pow(Math.min(1.0, 0.2126 * var8[0] + 0.7152 * var8[1] + 0.0722 * var8[2]), 0.45454545454545453);
   }

   static void pixel(double[] var0, double[] var1, double[] var2, double var3, double var5, double[] var7) {
      double[] var8 = new double[3];

      for (int var9 = 0; var9 < 3; var9++) {
         var8[var9] = var0[var9] + var1[var9];
      }

      shown(var8, var5, var7);
      if (!(var3 <= 0.0)) {
         double[] var14 = new double[3];
         double[] var10 = new double[3];
         shown(var0, var5, var14);
         screen(var2[0], var2[1], var2[2], 1.0, var10);

         for (int var11 = 0; var11 < 3; var11++) {
            double var12 = Math.min(PallLight.display(PallLight.linear(var14[var11]) + var10[var11]), 1.0);
            var7[var11] += (var12 - var7[var11]) * var3;
         }
      }
   }

   static void shown(double[] var0, double var1, double[] var3) {
      double var4 = var1;
      double[] var6 = new double[3];

      for (int var7 = 0; var7 < 3; var7++) {
         var6[var7] = var0[var7] / Math.max(var1, 1.0E-4);
      }

      double var17 = 0.2126 * var6[0] + 0.7152 * var6[1] + 0.0722 * var6[2];
      if (var17 > 1.0 && var1 > 1.0E-4) {
         var4 = Math.min(var1 * var17, 1.0);

         for (int var9 = 0; var9 < 3; var9++) {
            var6[var9] *= var1 / var4;
         }
      }

      double var18 = 0.15 * Math.max(0.2126 * var6[0] + 0.7152 * var6[1] + 0.0722 * var6[2] - 1.0, 0.0);
      double[] var11 = new double[3];

      for (int var12 = 0; var12 < 3; var12++) {
         var11[var12] = PallLight.display(var6[var12] + var18);
      }

      double var19 = Math.max(var11[0], Math.max(var11[1], var11[2]));
      double var14 = var19 <= 0.6 ? 1.0 : (0.6 + 0.4 * (1.0 - Math.exp(-(var19 - 0.6) / 0.4))) / var19;

      for (int var16 = 0; var16 < 3; var16++) {
         var3[var16] = var11[var16] * var14 * var4;
      }
   }

   public static double overexposure(double var0, double var2) {
      double var4 = Math.max(var0, 1.0);
      return var2 <= 0.0 ? var4 : Math.pow(var4, Math.exp(-var2 / 0.2));
   }

   public static double settled(double var0, double var2) {
      return var0 <= var2 ? 0.0 : 0.2 * Math.log(Math.log(var0) / Math.log(var2));
   }
}
