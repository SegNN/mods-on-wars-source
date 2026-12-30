package com.flpv.inbound.client.far;

import com.flpv.inbound.client.fx.plume.FlameModel;

public final class Sight {
   public static final double KOSCHMIEDER = 3.912;
   public static final double CLEAR = 20000.0;
   public static final double RAIN = 5000.0;
   public static final double THUNDER = 1000.0;
   public static final double MIN_PIXELS = 1.5;
   public static final double THRESHOLD = 0.02;
   public static final double ADAPT = 4.0;
   public static final double GLARE = 0.6;
   public static final double HALO = 0.6;
   public static final double SCATTER = 0.01;
   public static final double VEIL = 0.7;
   public static final double VEIL_MAX = 0.17;
   public static final double VEIL_PEAK = 0.22;
   public static final double WHITE = 32.0;
   public static final double RAYLEIGH = 1.16E-5;
   public static final double HAZE_HEIGHT = 1200.0;
   public static final double AIR_HEIGHT = 8000.0;

   private Sight() {
   }

   public static double range(float var0, float var1) {
      double var2 = 5.0E-5 + var0 * 1.5000000000000001E-4 + var1 * 8.0E-4;
      return 1.0 / var2;
   }

   public static double transmittance(double var0, double var2) {
      return Math.exp(-3.912 * var0 / var2);
   }

   static double along(double var0) {
      return Math.abs(var0) < 1.0E-4 ? 1.0 - 0.5 * var0 : -Math.expm1(-var0) / var0;
   }

   public static void point(double var0, double var2, double var4, double var6, double var8, double[] var10) {
      double var11 = var0 / Math.max(var6, 1.0E-6);
      double var13 = var2 * var4 * var11 * var11;
      double var15 = Math.max(Math.max(var11, 0.75 * var8), Math.sqrt(var13));
      var10[0] = var15 * var6;
      var10[1] = Math.min(1.0, var13 / (var15 * var15));
   }

   public static void body(double var0, double var2, double var4, double[] var6) {
      double var7 = var0 / Math.max(var2, 1.0E-6);
      double var9 = Math.max(var7, 0.75 * var4);
      var6[0] = var9 * var2;
      var6[1] = var7 / var9 * (var7 / var9);
   }

   public static void light(double var0, double var2, double var4, double var6, double[] var8) {
      double var9 = var0 / Math.max(var4, 1.0E-6);
      double var11 = Math.max(var9, 0.75 * var6);
      double var13 = var9 / var11 * (var9 / var11);
      double var15 = var11 * var4;
      double var17 = var15 * (1.0 + 0.6 * Math.log1p(Math.max(0.0, var2)));
      double var19 = Math.min(var9 * Math.sqrt(0.7 * Math.max(0.0, var2)), 0.17) * var4;
      var8[0] = var15;
      var8[1] = var13;
      var8[2] = var2 * var13;
      var8[3] = var17;
      var8[4] = var19 > var17 ? var19 : 0.0;
   }

   public static double adapted(double var0, double var2) {
      return var0 / Math.pow(var2, 4.0);
   }

   public static double exposure(double var0, double var2) {
      return 1.0 / (Math.pow(var0, 4.0) + Math.max(0.0, var2));
   }

   public static float[] onScreen(int var0, double var1, float var3) {
      return onScreen((var0 >> 16 & 0xFF) / 255.0F, (var0 >> 8 & 0xFF) / 255.0F, (var0 & 0xFF) / 255.0F, var1, var3);
   }

   public static float[] onScreen(float var0, float var1, float var2, double var3, float var5) {
      double var6 = Math.min(1.0, Math.max(0.0, var3));
      double var8 = var3 > 1.0 ? Math.min(1.0, Math.log(var3) / Math.log(32.0)) : 0.0;
      float[] var10 = new float[]{var0, var1, var2};
      float[] var11 = new float[3];

      for (int var12 = 0; var12 < 3; var12++) {
         double var13 = Math.max(0.0F, Math.min(1.0F, var10[var12]));
         double var15 = var13 <= 0.04045 ? var13 / 12.92 : Math.pow((var13 + 0.055) / 1.055, 2.4);
         var11[var12] = (float)FlameModel.srgb((var15 + (1.0 - var15) * var8) * var6) * var5;
      }

      return var11;
   }

   public record Air(double haze, double clean, double weather) {
      public static Sight.Air at(double var0, double var2) {
         double var4 = Math.max(0.0, var0);
         double var6 = 1.9559999999999998E-4;
         double var8 = Math.min(1.16E-5, var6);
         return new Sight.Air((var6 - var8) * Math.exp(-var4 / 1200.0), var8 * Math.exp(-var4 / 8000.0), Math.max(0.0, 3.912 / var2 - var6));
      }

      public double transmittance(double var1, double var3) {
         return Math.exp(-var1 * (this.haze * Sight.along(var3 / 1200.0) + this.clean * Sight.along(var3 / 8000.0) + this.weather));
      }
   }
}
