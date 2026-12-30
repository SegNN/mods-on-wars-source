package com.flpv.client.guitar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.DoubleConsumer;

final class GuitarEar {
   static final int RATE = 22050;
   private static final int N = 4096;
   private static final int HOP = 441;
   private static final int NOTES = 49;
   private static final int OVERTONES = 8;
   private static final int SHORT = 1024;
   private static final int STEP = 220;
   private static final double[] MAJOR = new double[]{6.35, 2.23, 3.48, 2.33, 4.38, 4.09, 2.52, 5.19, 2.39, 3.66, 2.29, 2.88};
   private static final double[] MINOR = new double[]{6.33, 2.68, 3.52, 5.38, 2.6, 3.53, 2.54, 4.75, 3.98, 2.69, 3.34, 3.17};
   private static final int[] IN_MAJOR = new int[]{0, 2, 4, 5, 7, 9, 11};
   private static final int[] IN_MINOR = new int[]{0, 2, 3, 5, 7, 8, 10};
   private static final int[] OVER = new int[]{12, 19, 24, 28, 31, 36, -12, -19, -24, -1, 1};
   private static final double[] PART = new double[]{0.62, 0.5, 0.42, 0.32, 0.3, 0.25, 0.55, 0.3, 0.3, 0.7, 0.7};

   private GuitarEar() {
   }

   static Tune listen(float[] var0, DoubleConsumer var1) {
      float var2 = 1.0E-9F;

      for (float var6 : var0) {
         var2 = Math.max(var2, Math.abs(var6));
      }

      int var13 = Math.max(1, (var0.length - 4096) / 441 + 1);
      double[][] var14 = new double[var13][];
      double[] var15 = new double[var13];
      salience(var0, var2, var14, var15, var1);
      double[][] var16 = new double[var13][49];
      double[] var7 = new double[5];

      for (int var8 = 0; var8 < var13; var8++) {
         int var9 = Math.max(0, var8 - 2);
         int var10 = Math.min(var13, var8 + 3);

         for (int var11 = 0; var11 < 49; var11++) {
            for (int var12 = var9; var12 < var10; var12++) {
               var7[var12 - var9] = var14[var12][var11];
            }

            Arrays.sort(var7, 0, var10 - var9);
            int var20 = (var10 - var9) / 2;
            var16[var8][var11] = (var10 - var9) % 2 == 1 ? var7[var20] : (var7[var20 - 1] + var7[var20]) / 2.0;
         }
      }

      double var17 = 0.03 * percentile(var15, 0.95);
      double[] var18 = flux(var0, var2);
      var1.accept(0.97);
      List var19 = begins(var18);
      boolean[] var21 = key(var16, var15, var17);
      return Tune.of(notes(var16, var15, var17, var19, var18.length, var21));
   }

   private static List<int[]> notes(double[][] var0, double[] var1, double var2, List<Integer> var4, int var5, boolean[] var6) {
      ArrayList var7 = new ArrayList();
      int var8 = var0.length;
      double[] var9 = new double[49];
      double[] var10 = new double[49];
      double[] var11 = new double[49];
      Arrays.fill(var9, -9.0E9);

      for (int var12 = 0; var12 < var4.size(); var12++) {
         int var13 = (Integer)var4.get(var12);
         int var14 = var12 + 1 < var4.size() ? (Integer)var4.get(var12 + 1) : var5;

         for (int var15 = var13; var15 < Math.max(var13 + 1, var14 - 30); var15 += 50) {
            int var16 = var15 * 220;
            int var17 = Math.floorDiv(var16 - 1024, 441);
            int var18 = Math.min(var8 - 1, Math.max(0, var17 + 1));
            int var19 = Math.min(var8, Math.max(var18 + 2, Math.min(Math.floorDiv(var14 * 220 - 2048, 441) + 2, var18 + 9)));
            double var20 = 0.0;

            for (int var22 = 0; var22 < 49; var22++) {
               double var23 = 0.0;

               for (int var25 = var18; var25 < var19; var25++) {
                  var23 += var0[var25][var22];
               }

               var10[var22] = var19 > var18 ? var23 / (var19 - var18) : var0[var18][var22];
               var11[var22] = var10[var22] * (var6[(var22 + 40) % 12] ? 1.0 : 0.72) * (var22 + 40 >= 60 ? 1.15 : 1.0);
               var20 = Math.max(var20, var11[var22]);
            }

            if (!(var20 <= 1.0E-6) && !(var1[var18] <= var2)) {
               double[] var31 = var0[Math.max(0, Math.min(var8 - 1, var17 - 7))];
               int[] var32 = new int[4];
               int var24 = 0;

               for (int var33 = 0; var24 < 4 && var33 < 12; var33++) {
                  int var26 = 0;

                  for (int var27 = 1; var27 < 49; var27++) {
                     if (var11[var27] > var11[var26]) {
                        var26 = var27;
                     }
                  }

                  double var34 = var11[var26];
                  if (var34 < 0.4 * var20) {
                     break;
                  }

                  var11[var26] = -1.0;
                  boolean var29 = false;

                  for (int var30 = 0; var30 < var24; var30++) {
                     var29 |= Math.abs(var26 - var32[var30]) <= 2 || var26 + 40 < 55 && var32[var30] + 40 < 55;
                  }

                  if (!var29) {
                     var32[var24++] = var26;

                     for (int var35 = 0; var35 < OVER.length; var35++) {
                        if (var26 + OVER[var35] >= 0 && var26 + OVER[var35] < 49) {
                           var11[var26 + OVER[var35]] = var11[var26 + OVER[var35]] - PART[var35] * var34;
                        }
                     }

                     var11[var26] = -1.0;
                     boolean var36 = var15 != var13 || var10[var26] > 1.18 * var31[var26];
                     if (!(var16 - var9[var26] < 1984.5) && (var36 || !(var16 - var9[var26] < 9922.5))) {
                        var9[var26] = var16;
                        var7.add(
                           new int[]{
                              (int)Math.round(var16 * 1000.0 / 22050.0), var26 + 40, (int)Math.round(127.0 * Math.min(1.0, 0.35 + 0.65 * var34 / var20))
                           }
                        );
                     }
                  }
               }
            }
         }
      }

      return var7;
   }

   private static void salience(float[] var0, float var1, double[][] var2, double[] var3, DoubleConsumer var4) {
      GuitarEar.Fft var5 = new GuitarEar.Fft(4096);
      int[][] var6 = new int[49][8];
      int[][] var7 = new int[49][8];

      for (int var8 = 0; var8 < 49; var8++) {
         double var9 = 440.0 * Math.pow(2.0, (var8 + 40 - 69) / 12.0);

         for (int var11 = 0; var11 < 8; var11++) {
            double var12 = var9 * (var11 + 1) * 4096.0 / 22050.0;
            double var14 = Math.max(0.9, var12 * 0.022);
            var6[var8][var11] = (int)Math.ceil(var12 - var14);
            var7[var8][var11] = (int)(var12 + var14);
         }
      }

      int[] var26 = new int[25];

      for (int var27 = 0; var27 < 25; var27++) {
         var26[var27] = (int)(40.0 * Math.pow(2.0, var27 / 3.0) * 4096.0 / 22050.0);
      }

      double[] var28 = new double[8];
      double[] var10 = new double[24];
      double[] var29 = new double[24];
      double[] var30 = new double[8];

      for (int var13 = 0; var13 < 8; var13++) {
         var28[var13] = Math.pow(0.8, var13);
      }

      for (int var31 = 0; var31 < 24; var31++) {
         var10[var31] = (var26[var31] + var26[var31 + 1]) / 2.0;
      }

      short var32 = 2049;
      byte var33 = 11;
      double[] var15 = new double[var32];

      for (int var16 = 0; var16 < var2.length; var16++) {
         if ((var16 & 0xFF) == 0) {
            var4.accept(0.9 * var16 / var2.length);
         }

         var5.power(var0, var16 * 441, var1, var15);
         double var17 = 0.0;

         for (double var22 : var15) {
            var17 += var22;
         }

         var3[var16] = Math.sqrt(var17);

         for (int var34 = 0; var34 < 24; var34++) {
            double var36 = 0.0;

            for (int var41 = var26[var34]; var41 < var26[var34 + 1] && var41 < var32; var41++) {
               var36 += var15[var41];
            }

            var29[var34] = var26[var34 + 1] > var26[var34] ? Math.sqrt(var36 / (var26[var34 + 1] - var26[var34])) : 0.0;
         }

         int var35 = 0;

         for (int var37 = 0; var37 < var32; var37++) {
            if (var37 < var33) {
               var15[var37] = 0.0;
            } else {
               while (var35 < 23 && var10[var35 + 1] < var37) {
                  var35++;
               }

               double var39 = var37 <= var10[0]
                  ? var29[0]
                  : (var35 >= 23 ? var29[23] : var29[var35] + (var29[var35 + 1] - var29[var35]) * (var37 - var10[var35]) / (var10[var35 + 1] - var10[var35]));
               var15[var37] = Math.sqrt(var15[var37]) / Math.pow(var39 + 1.0E-9, 0.6);
            }
         }

         double[] var38 = var2[var16] = new double[49];

         for (int var40 = 0; var40 < 49; var40++) {
            double var42 = 0.0;

            for (int var24 = 0; var24 < 8; var24++) {
               var30[var24] = 0.0;
               if (var7[var40][var24] < var32) {
                  for (int var25 = var6[var40][var24]; var25 <= var7[var40][var24]; var25++) {
                     var30[var24] = Math.max(var30[var24], var15[var25]);
                  }
               }

               var42 += var28[var24] * var30[var24];
            }

            double var43 = (var30[1] + var30[2] + var30[3] + var30[4]) / 4.0 + 1.0E-9;
            var38[var40] = var42 * (0.25 + 0.75 * Math.min(1.0, var30[0] / (0.6 * var43)));
         }
      }
   }

   private static double[] flux(float[] var0, float var1) {
      GuitarEar.Fft var2 = new GuitarEar.Fft(1024);
      int var3 = Math.max(0, (var0.length - 1024) / 220 + 1);
      int var4 = Math.max(var3, 8);
      int[] var5 = new int[49];
      int var6 = 0;

      for (int var7 = 0; var7 < 49; var7++) {
         int var8 = Math.max(1, Math.min(512, (int)(60.0 * Math.pow(2.0, var7 / 6.0) * 1024.0 / 22050.0)));
         if (var6 == 0 || var5[var6 - 1] != var8) {
            var5[var6++] = var8;
         }
      }

      double[] var18 = new double[var4];
      double[] var19 = new double[513];
      double[] var9 = new double[var6 - 1];
      double[] var10 = new double[var6 - 1];

      for (int var11 = 0; var11 < var3; var11++) {
         var2.power(var0, var11 * 220, var1, var19);
         double var12 = 0.0;

         for (int var14 = 0; var14 < var6 - 1; var14++) {
            double var15 = 0.0;

            for (int var17 = var5[var14]; var17 < var5[var14 + 1]; var17++) {
               var15 += Math.sqrt(var19[var17]);
            }

            var9[var14] = Math.log1p(20.0 * var15 / (var5[var14 + 1] - var5[var14]));
            var12 += Math.max(0.0, var9[var14] - var10[var14]);
         }

         if (var11 > 0) {
            var18[var11] = var12;
         }

         double[] var22 = var10;
         var10 = var9;
         var9 = var22;
      }

      double[] var20 = (double[])var18.clone();
      double[] var21 = new double[var4];
      System.arraycopy(var18, 0, var20, 2, var4 - 2);

      for (int var13 = 0; var13 < var4; var13++) {
         var21[var13] = 0.25 * (var13 > 0 ? var20[var13 - 1] : 0.0) + 0.5 * var20[var13] + 0.25 * (var13 < var4 - 1 ? var20[var13 + 1] : 0.0);
      }

      return var21;
   }

   private static List<Integer> begins(double[] var0) {
      ArrayList var1 = new ArrayList();
      double var2 = 0.06 * percentile(var0, 0.95);
      int var4 = -99;

      for (int var5 = 3; var5 < var0.length - 3; var5++) {
         double var6 = 0.0;
         double var8 = 0.0;

         for (int var10 = Math.max(0, var5 - 4); var10 < Math.min(var0.length, var5 + 5); var10++) {
            var6 = Math.max(var6, var0[var10]);
         }

         if (!(var0[var5] < var6) && var5 - var4 >= 8) {
            int var13 = Math.max(0, var5 - 12);
            int var11 = Math.min(var0.length, var5 + 13);

            for (int var12 = var13; var12 < var11; var12++) {
               var8 += var0[var12];
            }

            if (!(var0[var5] <= var8 / (var11 - var13) * 1.35 + var2)) {
               var1.add(var5);
               var4 = var5;
            }
         }
      }

      return var1;
   }

   private static boolean[] key(double[][] var0, double[] var1, double var2) {
      double[] var4 = new double[12];

      for (int var5 = 0; var5 < var0.length; var5++) {
         if (var1[var5] > var2) {
            for (int var6 = 0; var6 < 49; var6++) {
               var4[(var6 + 40) % 12] = var4[(var6 + 40) % 12] + var0[var5][var6];
            }
         }
      }

      double var14 = -9.0;
      int var7 = 0;
      boolean var8 = false;

      for (int var9 = 0; var9 < 12; var9++) {
         for (int var10 = 0; var10 < 2; var10++) {
            double var11 = like(var4, var10 == 0 ? MAJOR : MINOR, var9);
            if (var11 > var14) {
               var14 = var11;
               var7 = var9;
               var8 = var10 == 1;
            }
         }
      }

      boolean[] var15 = new boolean[12];

      for (int var13 : var8 ? IN_MINOR : IN_MAJOR) {
         var15[(var7 + var13) % 12] = true;
      }

      return var15;
   }

   private static double like(double[] var0, double[] var1, int var2) {
      double var3 = Arrays.stream(var0).average().orElse(0.0);
      double var5 = Arrays.stream(var1).average().orElse(0.0);
      double var7 = 0.0;
      double var9 = 1.0E-12;
      double var11 = 1.0E-12;

      for (int var13 = 0; var13 < 12; var13++) {
         double var14 = var0[var13] - var3;
         double var16 = var1[(var13 - var2 + 12) % 12] - var5;
         var7 += var14 * var16;
         var9 += var14 * var14;
         var11 += var16 * var16;
      }

      return var7 / Math.sqrt(var9 * var11);
   }

   private static double percentile(double[] var0, double var1) {
      double[] var3 = (double[])var0.clone();
      Arrays.sort(var3);
      double var4 = var1 * (var3.length - 1);
      int var6 = (int)var4;
      return var6 + 1 < var3.length ? var3[var6] + (var3[var6 + 1] - var3[var6]) * (var4 - var6) : var3[var6];
   }

   private static final class Fft {
      private final int n;
      private final double[] window;
      private final double[] cos;
      private final double[] sin;
      private final double[] re;
      private final double[] im;
      private final int[] turn;

      Fft(int var1) {
         this.n = var1;
         this.window = new double[var1];
         this.cos = new double[var1 / 2];
         this.sin = new double[var1 / 2];
         this.re = new double[var1];
         this.im = new double[var1];
         this.turn = new int[var1];
         int var2 = Integer.numberOfTrailingZeros(var1);

         for (int var3 = 0; var3 < var1; var3++) {
            this.window[var3] = 0.5 - 0.5 * Math.cos((Math.PI * 2) * var3 / var1);
            this.turn[var3] = Integer.reverse(var3) >>> 32 - var2;
         }

         for (int var4 = 0; var4 < var1 / 2; var4++) {
            this.cos[var4] = Math.cos((Math.PI * 2) * var4 / var1);
            this.sin[var4] = -Math.sin((Math.PI * 2) * var4 / var1);
         }
      }

      void power(float[] var1, int var2, double var3, double[] var5) {
         for (int var6 = 0; var6 < this.n; var6++) {
            int var7 = var2 + var6;
            this.re[this.turn[var6]] = var7 < var1.length ? var1[var7] / var3 * this.window[var6] : 0.0;
            this.im[var6] = 0.0;
         }

         for (byte var17 = 1; var17 < this.n; var17 *= 2) {
            int var19 = this.n / (2 * var17);

            for (int var8 = 0; var8 < this.n; var8 += 2 * var17) {
               int var9 = 0;

               for (int var10 = 0; var9 < var17; var10 += var19) {
                  int var11 = var8 + var9;
                  int var12 = var11 + var17;
                  double var13 = this.re[var12] * this.cos[var10] - this.im[var12] * this.sin[var10];
                  double var15 = this.re[var12] * this.sin[var10] + this.im[var12] * this.cos[var10];
                  this.re[var12] = this.re[var11] - var13;
                  this.im[var12] = this.im[var11] - var15;
                  this.re[var11] = this.re[var11] + var13;
                  this.im[var11] = this.im[var11] + var15;
                  var9++;
               }
            }
         }

         for (int var18 = 0; var18 <= this.n / 2; var18++) {
            var5[var18] = this.re[var18] * this.re[var18] + this.im[var18] * this.im[var18];
         }
      }
   }
}
