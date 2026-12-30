package com.flpv.inbound.client.fx.layer;

import java.util.Arrays;
import java.util.Random;

public final class VolumeNoise {
   public static final int SIZE = 64;
   public static final int CHANNELS = 3;
   private static final int BASE_CELLS = 4;

   private VolumeNoise() {
   }

   public static byte[] generate(int var0, long var1) {
      Random var3 = new Random(var1);
      int[] var4 = new int[512];
      int[] var5 = new int[256];
      int var6 = 0;

      while (var6 < 256) {
         var5[var6] = var6++;
      }

      for (int var33 = 255; var33 > 0; var33--) {
         int var7 = var3.nextInt(var33 + 1);
         int var8 = var5[var33];
         var5[var33] = var5[var7];
         var5[var7] = var8;
      }

      for (int var34 = 0; var34 < 512; var34++) {
         var4[var34] = var5[var34 & 0xFF];
      }

      VolumeNoise.Cells[] var35 = new VolumeNoise.Cells[5];

      for (int var36 = 0; var36 < var35.length; var36++) {
         var35[var36] = new VolumeNoise.Cells(4 << var36, var3.nextLong());
      }

      byte[] var37 = new byte[var0 * var0 * var0 * 3];
      double[] var38 = new double[var0 * var0 * var0];
      double[] var9 = new double[var38.length];
      double[] var10 = new double[var38.length];

      for (int var11 = 0; var11 < var0; var11++) {
         for (int var12 = 0; var12 < var0; var12++) {
            for (int var13 = 0; var13 < var0; var13++) {
               double var14 = (double)var13 / var0;
               double var16 = (double)var12 / var0;
               double var18 = (double)var11 / var0;
               double var20 = 0.0;
               double var22 = 1.0;
               double var24 = 0.0;

               for (int var26 = 0; var26 < 3; var26++) {
                  int var27 = 4 << var26;
                  var20 += var22 * perlin(var14 * var27, var16 * var27, var18 * var27, var27, var4);
                  var24 += var22;
                  var22 *= 0.5;
               }

               var20 = clamp01(0.5 + 0.5 * var20 / var24 * 1.6);
               double var40 = 0.625 * var35[0].f1(var14, var16, var18) + 0.25 * var35[1].f1(var14, var16, var18) + 0.125 * var35[2].f1(var14, var16, var18);
               double var28 = clamp01(remap(var20, var40 - 1.0, 1.0));
               double var30 = 0.625 * var35[2].f1(var14, var16, var18) + 0.25 * var35[3].f1(var14, var16, var18) + 0.125 * var35[4].f1(var14, var16, var18);
               int var32 = (var11 * var0 + var12) * var0 + var13;
               var38[var32] = var28;
               var9[var32] = var30;
               var10[var32] = var40;
            }
         }
      }

      equalize(var38, var37, 0);
      equalize(var9, var37, 1);
      equalize(var10, var37, 2);
      return var37;
   }

   private static void equalize(double[] var0, byte[] var1, int var2) {
      Integer[] var3 = new Integer[var0.length];

      for (int var4 = 0; var4 < var3.length; var4++) {
         var3[var4] = var4;
      }

      Arrays.sort(var3, (var1x, var2x) -> Double.compare(var0[var1x], var0[var2x]));

      for (int var5 = 0; var5 < var3.length; var5++) {
         var1[3 * var3[var5] + var2] = (byte)(var5 * 256L / var3.length);
      }
   }

   public static double shape(double var0, double var2, double var4) {
      return smoothstep(0.4 - 0.45 * var4, 0.7, var0 - 0.3 * (1.0 - var2)) / (0.3 + 0.225 * var4);
   }

   public static double detail(double var0) {
      return 0.3 + 1.4 * smoothstep(0.2, 0.8, var0);
   }

   static double perlin(double var0, double var2, double var4, int var6, int[] var7) {
      int var8 = (int)Math.floor(var0);
      int var9 = (int)Math.floor(var2);
      int var10 = (int)Math.floor(var4);
      double var11 = var0 - var8;
      double var13 = var2 - var9;
      double var15 = var4 - var10;
      double var17 = fade(var11);
      double var19 = fade(var13);
      double var21 = fade(var15);
      double var23 = 0.0;

      for (int var25 = 0; var25 < 8; var25++) {
         int var26 = var25 & 1;
         int var27 = var25 >> 1 & 1;
         int var28 = var25 >> 2 & 1;
         int var29 = var7[var7[var7[Math.floorMod(var8 + var26, var6)] + Math.floorMod(var9 + var27, var6)] + Math.floorMod(var10 + var28, var6)];
         double var30 = grad(var29, var11 - var26, var13 - var27, var15 - var28);
         var23 += var30 * (var26 == 1 ? var17 : 1.0 - var17) * (var27 == 1 ? var19 : 1.0 - var19) * (var28 == 1 ? var21 : 1.0 - var21);
      }

      return var23;
   }

   private static double fade(double var0) {
      return var0 * var0 * var0 * (var0 * (var0 * 6.0 - 15.0) + 10.0);
   }

   private static double grad(int var0, double var1, double var3, double var5) {
      int var7 = var0 & 15;
      double var8 = var7 < 8 ? var1 : var3;
      double var10 = var7 < 4 ? var3 : (var7 != 12 && var7 != 14 ? var5 : var1);
      return ((var7 & 1) == 0 ? var8 : -var8) + ((var7 & 2) == 0 ? var10 : -var10);
   }

   private static double remap(double var0, double var2, double var4) {
      return (var0 - var2) / (var4 - var2);
   }

   private static double clamp01(double var0) {
      return Math.max(0.0, Math.min(1.0, var0));
   }

   static double smoothstep(double var0, double var2, double var4) {
      double var6 = clamp01((var4 - var0) / (var2 - var0));
      return var6 * var6 * (3.0 - 2.0 * var6);
   }

   private static final class Cells {
      final int n;
      final double[] px;
      final double[] py;
      final double[] pz;

      Cells(int var1, long var2) {
         this.n = var1;
         Random var4 = new Random(var2);
         this.px = new double[var1 * var1 * var1];
         this.py = new double[var1 * var1 * var1];
         this.pz = new double[var1 * var1 * var1];

         for (int var5 = 0; var5 < this.px.length; var5++) {
            this.px[var5] = var4.nextDouble();
            this.py[var5] = var4.nextDouble();
            this.pz[var5] = var4.nextDouble();
         }
      }

      double f1(double var1, double var3, double var5) {
         double var7 = var1 * this.n;
         double var9 = var3 * this.n;
         double var11 = var5 * this.n;
         int var13 = (int)Math.floor(var7);
         int var14 = (int)Math.floor(var9);
         int var15 = (int)Math.floor(var11);
         double var16 = 9.0;

         for (int var18 = -1; var18 <= 1; var18++) {
            for (int var19 = -1; var19 <= 1; var19++) {
               for (int var20 = -1; var20 <= 1; var20++) {
                  int var21 = var13 + var20;
                  int var22 = var14 + var19;
                  int var23 = var15 + var18;
                  int var24 = (Math.floorMod(var23, this.n) * this.n + Math.floorMod(var22, this.n)) * this.n + Math.floorMod(var21, this.n);
                  double var25 = var21 + this.px[var24] - var7;
                  double var27 = var22 + this.py[var24] - var9;
                  double var29 = var23 + this.pz[var24] - var11;
                  var16 = Math.min(var16, var25 * var25 + var27 * var27 + var29 * var29);
               }
            }
         }

         return VolumeNoise.clamp01(1.0 - Math.sqrt(var16));
      }
   }
}
