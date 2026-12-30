package com.flpv.inbound.client.fx.layer;

import java.util.Random;

public final class BlueNoise {
   public static final int SIZE = 64;
   private static final double SIGMA = 1.5;

   private BlueNoise() {
   }

   public static byte[] generate(int var0, long var1) {
      int var3 = var0 * var0;
      double[] var4 = new double[var3];

      for (int var5 = 0; var5 < var0; var5++) {
         for (int var6 = 0; var6 < var0; var6++) {
            int var7 = Math.min(var6, var0 - var6);
            int var8 = Math.min(var5, var0 - var5);
            var4[var5 * var0 + var6] = Math.exp(-(var7 * var7 + var8 * var8) / 4.5);
         }
      }

      boolean[] var15 = new boolean[var3];
      double[] var16 = new double[var3];
      Random var17 = new Random(var1);
      int var18 = 0;

      while (var18 < var3 / 10) {
         int var9 = var17.nextInt(var3);
         if (!var15[var9]) {
            var15[var9] = true;
            var18++;
            splat(var16, var4, var0, var9, 1);
         }
      }

      for (int var19 = 0; var19 < 4 * var3; var19++) {
         int var10 = extreme(var16, var15, true, true);
         var15[var10] = false;
         splat(var16, var4, var0, var10, -1);
         int var11 = extreme(var16, var15, false, false);
         var15[var11] = true;
         splat(var16, var4, var0, var11, 1);
         if (var11 == var10) {
            break;
         }
      }

      int[] var20 = new int[var3];
      boolean[] var21 = (boolean[])var15.clone();
      double[] var22 = (double[])var16.clone();
      int var13 = var18 - 1;

      while (var13 >= 0) {
         int var12 = extreme(var22, var21, true, true);
         var21[var12] = false;
         splat(var22, var4, var0, var12, -1);
         var20[var12] = var13--;
      }

      var13 = var18;

      while (var13 < var3) {
         int var23 = extreme(var16, var15, false, false);
         var15[var23] = true;
         splat(var16, var4, var0, var23, 1);
         var20[var23] = var13++;
      }

      byte[] var25 = new byte[var3];

      for (int var14 = 0; var14 < var3; var14++) {
         var25[var14] = (byte)(var20[var14] * 256L / var3);
      }

      return var25;
   }

   private static void splat(double[] var0, double[] var1, int var2, int var3, int var4) {
      int var5 = var3 % var2;
      int var6 = var3 / var2;

      for (int var7 = 0; var7 < var2; var7++) {
         int var8 = Math.floorMod(var7 - var6, var2) * var2;

         for (int var9 = 0; var9 < var2; var9++) {
            var0[var7 * var2 + var9] = var0[var7 * var2 + var9] + var4 * var1[var8 + Math.floorMod(var9 - var5, var2)];
         }
      }
   }

   private static int extreme(double[] var0, boolean[] var1, boolean var2, boolean var3) {
      int var4 = -1;

      for (int var5 = 0; var5 < var0.length; var5++) {
         if (var1[var5] == var2 && (var4 < 0 || (var3 ? var0[var5] > var0[var4] : var0[var5] < var0[var4]))) {
            var4 = var5;
         }
      }

      return var4;
   }
}
