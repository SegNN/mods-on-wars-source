package com.flpv.inbound.client.sound;

public final class Acoustics {
   public static final double SPEED = 17.15;
   private static final double MIN_STEP = 0.05;
   private static final int MAX_STEPS = 400;

   private Acoustics() {
   }

   public static int emissions(Acoustics.Path var0, double var1, double var3, double var5, double var7, double[] var9) {
      double[] var10 = new double[3];
      double var11 = var0.maxSpeed() + 17.15;
      double var13 = var0.start();
      double var15 = var1;
      double var17 = distance(var0, var1, var3, var5, var7, var10);
      int var19 = 0;

      for (int var20 = 0; var20 < 400 && var19 < var9.length && var15 > var13; var20++) {
         double var21 = Math.max(var13, var15 - Math.max(Math.abs(var17) / var11, 0.05));
         double var23 = f(var0, var1, var3, var5, var7, var21, var10);
         if (var23 == 0.0 || var23 > 0.0 != var17 > 0.0) {
            var9[var19++] = refine(var0, var1, var3, var5, var7, var21, var23, var15, var10);
         }

         var15 = var21;
         var17 = var23;
      }

      while (var19 < var9.length && var15 > var13) {
         double var25 = Math.max(var13, var15 - 1.0);
         double var22 = f(var0, var1, var3, var5, var7, var25, var10);
         if (var22 == 0.0 || var22 > 0.0 != var17 > 0.0) {
            var9[var19++] = refine(var0, var1, var3, var5, var7, var25, var22, var15, var10);
         }

         var15 = var25;
         var17 = var22;
      }

      return var19;
   }

   private static double refine(
      Acoustics.Path var0, double var1, double var3, double var5, double var7, double var9, double var11, double var13, double[] var15
   ) {
      double var16 = f(var0, var1, var3, var5, var7, var13, var15);

      for (int var18 = 0; var18 < 40; var18++) {
         if (var11 == 0.0) {
            return var9;
         }

         if (var16 == 0.0) {
            return var13;
         }

         double var19 = var13 - var9 > 0.001 ? (var9 + var13) / 2.0 : var13 - var16 * (var13 - var9) / (var16 - var11);
         if (var13 - var9 <= 1.0E-9) {
            return var19;
         }

         double var21 = f(var0, var1, var3, var5, var7, var19, var15);
         if (Math.abs(var21) < 1.0E-9) {
            return var19;
         }

         if (var21 > 0.0 == var11 > 0.0) {
            var9 = var19;
            var11 = var21;
         } else {
            var13 = var19;
            var16 = var21;
         }
      }

      return (var9 + var13) / 2.0;
   }

   private static double f(Acoustics.Path var0, double var1, double var3, double var5, double var7, double var9, double[] var11) {
      return distance(var0, var9, var3, var5, var7, var11) - 17.15 * (var1 - var9);
   }

   public static double emissionTime(Acoustics.Path var0, double var1, double var3, double var5, double var7) {
      double[] var9 = new double[1];
      return emissions(var0, var1, var3, var5, var7, var9) > 0 ? var9[0] : Double.NaN;
   }

   private static double distance(Acoustics.Path var0, double var1, double var3, double var5, double var7, double[] var9) {
      var0.at(var1, var9);
      return Math.sqrt(sq(var9[0] - var3) + sq(var9[1] - var5) + sq(var9[2] - var7));
   }

   public static double doppler(double var0, double var2, double var4, double var6, double var8, double var10) {
      double var12 = var0 * var6 + var2 * var8 + var4 * var10;
      double var14 = 17.15 - var12;
      if (Math.abs(var14) < 1.0E-9) {
         var14 = Math.copySign(1.0E-9, var14);
      }

      return 17.15 / var14;
   }

   public static double smoothstep(double var0, double var2, double var4) {
      double var6 = Math.max(0.0, Math.min(1.0, (var4 - var0) / (var2 - var0)));
      return var6 * var6 * (3.0 - 2.0 * var6);
   }

   private static double sq(double var0) {
      return var0 * var0;
   }

   public interface Path {
      void at(double var1, double[] var3);

      double start();

      double maxSpeed();
   }
}
