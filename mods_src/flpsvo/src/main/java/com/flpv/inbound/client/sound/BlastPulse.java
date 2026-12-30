package com.flpv.inbound.client.sound;

public final class BlastPulse {
   public static final int RATE = 44100;
   static final double RISE_PA_S = 0.17;
   static final double HEARING_HZ = 20.0;
   static final double HIGHS_HZ = 2000.0;
   static final double TAIL = 0.25;
   static final double PEAK = 0.98;

   private BlastPulse() {
   }

   public static double friedlander(double var0, double var2) {
      double var4 = Math.max(0.0, var0) / var2;
      return (1.0 - var4) * Math.exp(-var4);
   }

   public static double riseSeconds(double var0) {
      return 0.17 / Math.max(var0, 1.0E-9);
   }

   public static short[] render(double var0, double var2, double var4) {
      double var6 = riseSeconds(var0);
      double var8 = Math.max(1.1337868480725624E-5, var6 / 2.1972);
      double var10 = 4.0 * var8 + 0.002;
      int var12 = (int)Math.ceil(44100.0 * (var10 + 0.25));
      double[] var13 = new double[var12];

      for (int var14 = 0; var14 < var12; var14++) {
         double var15 = var14 / 44100.0 - var10;
         var13[var14] = 0.5 * (1.0 + Math.tanh(var15 / var8)) * friedlander(var15, var2);
      }

      if (var4 < 1.0) {
         double var22 = Math.max(0.001, var4);
         lowpass(var13, 2000.0 * var22 / Math.sqrt(1.0 - var22 * var22));
      }

      highpass(var13, 20.0);
      int var23 = var12 / 4;

      for (int var24 = var12 - var23; var24 < var12; var24++) {
         var13[var24] *= 0.5 * (1.0 + Math.cos(Math.PI * (var24 - (var12 - var23)) / var23));
      }

      double var25 = 0.0;

      for (double var20 : var13) {
         var25 = Math.max(var25, Math.abs(var20));
      }

      short[] var26 = new short[var12];
      if (var25 <= 0.0) {
         return var26;
      } else {
         for (int var27 = 0; var27 < var12; var27++) {
            var26[var27] = (short)Math.round(var13[var27] / var25 * 0.98 * 32767.0);
         }

         return var26;
      }
   }

   static void lowpass(double[] var0, double var1) {
      double var3 = 1.0 - Math.exp((-Math.PI * 2) * var1 / 44100.0);
      double var5 = 0.0;

      for (int var7 = 0; var7 < var0.length; var7++) {
         var5 += var3 * (var0[var7] - var5);
         var0[var7] = var5;
      }
   }

   static void highpass(double[] var0, double var1) {
      double var3 = Math.tan(Math.PI * var1 / 44100.0);
      double var5 = Math.sqrt(0.5);
      double var7 = 1.0 / (1.0 + var3 / var5 + var3 * var3);
      double var9 = var7;
      double var11 = -2.0 * var7;
      double var13 = var7;
      double var15 = 2.0 * (var3 * var3 - 1.0) * var7;
      double var17 = (1.0 - var3 / var5 + var3 * var3) * var7;
      double var19 = 0.0;
      double var21 = 0.0;
      double var23 = 0.0;
      double var25 = 0.0;

      for (int var27 = 0; var27 < var0.length; var27++) {
         double var28 = var0[var27];
         double var30 = var9 * var28 + var11 * var19 + var13 * var21 - var15 * var23 - var17 * var25;
         var21 = var19;
         var19 = var28;
         var25 = var23;
         var23 = var30;
         var0[var27] = var30;
      }
   }
}
