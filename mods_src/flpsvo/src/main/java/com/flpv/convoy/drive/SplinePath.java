package com.flpv.convoy.drive;

import java.util.Arrays;

public final class SplinePath {
   public static final double STEP = 1.0;
   public static final double EXTEND = 40.0;
   private static final double ROUND_FROM = Math.toRadians(25.0);
   private final int n;
   private final double ds;
   private final double length;
   private final double[] xs;
   private final double[] ys;
   private final double[] zs;
   private final double[] theta;
   private final double[] kappa;
   private double lastDistance;

   private SplinePath(double[] var1, double[] var2, double[] var3, double var4) {
      this.n = var1.length;
      this.length = var4;
      this.ds = this.n > 1 ? var4 / (this.n - 1) : 1.0;
      this.xs = var1;
      this.ys = var2;
      this.zs = var3;
      this.theta = new double[this.n];
      this.kappa = new double[this.n];

      for (int var6 = 0; var6 < this.n; var6++) {
         int var7 = Math.max(0, var6 - 1);
         int var8 = Math.min(this.n - 1, var6 + 1);
         this.theta[var6] = Math.atan2(var3[var8] - var3[var7], var1[var8] - var1[var7]);
      }

      double[] var13 = new double[this.n];

      for (int var14 = 0; var14 < this.n; var14++) {
         int var16 = Math.max(0, var14 - 1);
         int var9 = Math.min(this.n - 1, var14 + 1);
         var13[var14] = var9 > var16 ? wrap(this.theta[var9] - this.theta[var16]) / ((var9 - var16) * this.ds) : 0.0;
      }

      for (int var15 = 0; var15 < this.n; var15++) {
         double var17 = 0.0;
         int var10 = 0;

         for (int var11 = -2; var11 <= 2; var11++) {
            int var12 = var15 + var11;
            if (var12 >= 0 && var12 < this.n) {
               var17 += var13[var12];
               var10++;
            }
         }

         this.kappa[var15] = var17 / var10;
      }
   }

   public static SplinePath build(double[] var0, double[] var1, double[] var2, double var3) {
      int var5 = 0;
      double[] var6 = new double[var0.length];
      double[] var7 = new double[var0.length];
      double[] var8 = new double[var0.length];

      for (int var9 = 0; var9 < var0.length; var9++) {
         if (var5 <= 0 || !(Math.hypot(var0[var9] - var6[var5 - 1], var2[var9] - var8[var5 - 1]) < 0.3)) {
            var6[var5] = var0[var9];
            var7[var5] = var1[var9];
            var8[var5] = var2[var9];
            var5++;
         }
      }

      if (var5 < 2) {
         return null;
      } else {
         double[][] var10 = var3 > 0.0
            ? round(var6, var7, var8, var5, var3)
            : new double[][]{Arrays.copyOf(var6, var5), Arrays.copyOf(var7, var5), Arrays.copyOf(var8, var5)};
         return sample(var10[0], var10[1], var10[2]);
      }
   }

   private static double[][] round(double[] var0, double[] var1, double[] var2, int var3, double var4) {
      int var6 = var3 * 3;
      double[] var7 = new double[var6];
      double[] var8 = new double[var6];
      double[] var9 = new double[var6];
      int var10 = 0;
      var7[var10] = var0[0];
      var8[var10] = var1[0];
      var9[var10++] = var2[0];

      for (int var11 = 1; var11 < var3 - 1; var11++) {
         double var12 = var0[var11] - var0[var11 - 1];
         double var14 = var2[var11] - var2[var11 - 1];
         double var16 = var0[var11 + 1] - var0[var11];
         double var18 = var2[var11 + 1] - var2[var11];
         double var20 = Math.hypot(var12, var14);
         double var22 = Math.hypot(var16, var18);
         double var24 = var12 / var20;
         double var26 = var14 / var20;
         double var28 = var16 / var22;
         double var30 = var18 / var22;
         double var32 = Math.abs(wrap(Math.atan2(var30, var28) - Math.atan2(var26, var24)));
         if (!(var32 < ROUND_FROM) && !(var32 > 3.0915926535897933)) {
            double var34 = Math.min(var4 * Math.tan(var32 / 2.0), 0.45 * Math.min(var20, var22));
            double var36 = var34 / Math.tan(var32 / 2.0);
            double var38 = var28 - var24;
            double var40 = var30 - var26;
            double var42 = Math.hypot(var38, var40);
            double var44 = var36 / Math.cos(var32 / 2.0) - var36;
            var7[var10] = var0[var11] - var24 * var34;
            var8[var10] = var1[var11];
            var9[var10++] = var2[var11] - var26 * var34;
            var7[var10] = var0[var11] + var38 / var42 * var44;
            var8[var10] = var1[var11];
            var9[var10++] = var2[var11] + var40 / var42 * var44;
            var7[var10] = var0[var11] + var28 * var34;
            var8[var10] = var1[var11];
            var9[var10++] = var2[var11] + var30 * var34;
         } else {
            var7[var10] = var0[var11];
            var8[var10] = var1[var11];
            var9[var10++] = var2[var11];
         }
      }

      var7[var10] = var0[var3 - 1];
      var8[var10] = var1[var3 - 1];
      var9[var10++] = var2[var3 - 1];
      return new double[][]{Arrays.copyOf(var7, var10), Arrays.copyOf(var8, var10), Arrays.copyOf(var9, var10)};
   }

   private static SplinePath sample(double[] var0, double[] var1, double[] var2) {
      int var3 = var0.length;
      int var4 = 16;

      for (int var5 = 0; var5 + 1 < var3; var5++) {
         var4 += Math.max(4, (int)Math.ceil(Math.hypot(var0[var5 + 1] - var0[var5], var2[var5 + 1] - var2[var5]) / 0.25)) + 2;
      }

      double[] var27 = new double[var4];
      double[] var6 = new double[var4];
      double[] var7 = new double[var4];
      double[] var8 = new double[var4];
      int var9 = 0;
      double[] var10 = new double[9];

      for (int var11 = 0; var11 + 1 < var3; var11++) {
         double[] var12 = new double[4];
         double[] var13 = new double[4];
         double[] var14 = new double[4];

         for (int var15 = 0; var15 < 4; var15++) {
            int var16 = var11 - 1 + var15;
            if (var16 < 0) {
               var12[var15] = 2.0 * var0[0] - var0[1];
               var13[var15] = 2.0 * var1[0] - var1[1];
               var14[var15] = 2.0 * var2[0] - var2[1];
            } else if (var16 >= var3) {
               var12[var15] = 2.0 * var0[var3 - 1] - var0[var3 - 2];
               var13[var15] = 2.0 * var1[var3 - 1] - var1[var3 - 2];
               var14[var15] = 2.0 * var2[var3 - 1] - var2[var3 - 2];
            } else {
               var12[var15] = var0[var16];
               var13[var15] = var1[var16];
               var14[var15] = var2[var16];
            }
         }

         double var31 = Math.hypot(var0[var11 + 1] - var0[var11], var2[var11 + 1] - var2[var11]);
         int var17 = Math.max(4, (int)Math.ceil(var31 / 0.25));

         for (int var18 = var11 == 0 ? 0 : 1; var18 <= var17; var18++) {
            catmull(var12, var13, var14, (double)var18 / var17, var10);
            var27[var9] = var10[0];
            var6[var9] = var10[1];
            var7[var9] = var10[2];
            if (var9 > 0) {
               var8[var9] = var8[var9 - 1] + Math.hypot(var27[var9] - var27[var9 - 1], var7[var9] - var7[var9 - 1]);
            }

            var9++;
         }
      }

      double var28 = var8[var9 - 1];
      int var29 = Math.max(2, (int)Math.ceil(var28 / 1.0) + 1);
      double[] var30 = new double[var29];
      double[] var32 = new double[var29];
      double[] var33 = new double[var29];
      double var34 = var28 / (var29 - 1);
      int var19 = 0;

      for (int var20 = 0; var20 < var29; var20++) {
         double var21 = var20 * var34;

         while (var19 < var9 - 2 && var8[var19 + 1] < var21) {
            var19++;
         }

         double var23 = var8[var19 + 1] - var8[var19];
         double var25 = var23 > 1.0E-9 ? (var21 - var8[var19]) / var23 : 0.0;
         var25 = Math.max(0.0, Math.min(1.0, var25));
         var30[var20] = var27[var19] + (var27[var19 + 1] - var27[var19]) * var25;
         var32[var20] = var6[var19] + (var6[var19 + 1] - var6[var19]) * var25;
         var33[var20] = var7[var19] + (var7[var19 + 1] - var7[var19]) * var25;
      }

      return new SplinePath(var30, var32, var33, var28);
   }

   private static void catmull(double[] var0, double[] var1, double[] var2, double var3, double[] var5) {
      double var6 = 0.0;
      double var8 = var6 + Math.sqrt(Math.max(1.0E-6, Math.hypot(var0[1] - var0[0], var2[1] - var2[0])));
      double var10 = var8 + Math.sqrt(Math.max(1.0E-6, Math.hypot(var0[2] - var0[1], var2[2] - var2[1])));
      double var12 = var10 + Math.sqrt(Math.max(1.0E-6, Math.hypot(var0[3] - var0[2], var2[3] - var2[2])));
      double var14 = var8 + (var10 - var8) * var3;
      var5[0] = bg(var0, var6, var8, var10, var12, var14);
      var5[1] = var1[1] + (var1[2] - var1[1]) * var3;
      var5[2] = bg(var2, var6, var8, var10, var12, var14);
   }

   private static double bg(double[] var0, double var1, double var3, double var5, double var7, double var9) {
      double var11 = var0[0] * (var3 - var9) / (var3 - var1) + var0[1] * (var9 - var1) / (var3 - var1);
      double var13 = var0[1] * (var5 - var9) / (var5 - var3) + var0[2] * (var9 - var3) / (var5 - var3);
      double var15 = var0[2] * (var7 - var9) / (var7 - var5) + var0[3] * (var9 - var5) / (var7 - var5);
      double var17 = var11 * (var5 - var9) / (var5 - var1) + var13 * (var9 - var1) / (var5 - var1);
      double var19 = var13 * (var7 - var9) / (var7 - var3) + var15 * (var9 - var3) / (var7 - var3);
      return var17 * (var5 - var9) / (var5 - var3) + var19 * (var9 - var3) / (var5 - var3);
   }

   static double wrap(double var0) {
      while (var0 > Math.PI) {
         var0 -= Math.PI * 2;
      }

      while (var0 < -Math.PI) {
         var0 += Math.PI * 2;
      }

      return var0;
   }

   public int samples() {
      return this.n;
   }

   public double length() {
      return this.length;
   }

   public double step() {
      return this.ds;
   }

   private int index(double var1) {
      return var1 <= 0.0 ? 0 : (var1 >= this.length ? this.n - 2 : (int)(var1 / this.ds));
   }

   private double frac(double var1, int var3) {
      return Math.max(0.0, Math.min(1.0, (var1 - var3 * this.ds) / this.ds));
   }

   public double x(double var1) {
      int var3 = this.index(var1);
      return this.xs[var3] + (this.xs[var3 + 1] - this.xs[var3]) * this.frac(var1, var3);
   }

   public double y(double var1) {
      int var3 = this.index(var1);
      return this.ys[var3] + (this.ys[var3 + 1] - this.ys[var3]) * this.frac(var1, var3);
   }

   public double z(double var1) {
      int var3 = this.index(var1);
      return this.zs[var3] + (this.zs[var3 + 1] - this.zs[var3]) * this.frac(var1, var3);
   }

   public double heading(double var1) {
      int var3 = this.index(var1);
      return this.theta[var3] + wrap(this.theta[var3 + 1] - this.theta[var3]) * this.frac(var1, var3);
   }

   public double curvature(double var1) {
      int var3 = this.index(var1);
      return this.kappa[var3] + (this.kappa[var3 + 1] - this.kappa[var3]) * this.frac(var1, var3);
   }

   public double curvatureAt(int var1) {
      return this.kappa[Math.max(0, Math.min(this.n - 1, var1))];
   }

   public double project(double var1, double var3, double var5, double var7, double var9) {
      int var11;
      int var12;
      if (Double.isNaN(var5)) {
         var11 = 0;
         var12 = this.n - 1;
      } else {
         var11 = Math.max(0, (int)Math.floor((var5 - var7) / this.ds));
         var12 = Math.min(this.n - 1, (int)Math.ceil((var5 + var9) / this.ds));
      }

      int var13 = var11;
      double var14 = Double.MAX_VALUE;

      for (int var16 = var11; var16 <= var12; var16++) {
         double var17 = this.xs[var16] - var1;
         double var19 = this.zs[var16] - var3;
         double var21 = var17 * var17 + var19 * var19;
         if (var21 < var14) {
            var14 = var21;
            var13 = var16;
         }
      }

      double var41 = var13 * this.ds;

      for (int var18 = Math.max(0, var13 - 1); var18 <= Math.min(this.n - 2, var13); var18++) {
         double var42 = this.xs[var18];
         double var43 = this.zs[var18];
         double var23 = this.xs[var18 + 1] - var42;
         double var25 = this.zs[var18 + 1] - var43;
         double var27 = var23 * var23 + var25 * var25;
         double var29 = var27 > 1.0E-12 ? ((var1 - var42) * var23 + (var3 - var43) * var25) / var27 : 0.0;
         double var31 = var18 == 0 ? -40.0 / this.ds : 0.0;
         double var33 = var18 == this.n - 2 ? 1.0 + 40.0 / this.ds : 1.0;
         var29 = Math.max(var31, Math.min(var33, var29));
         double var35 = var42 + var23 * var29 - var1;
         double var37 = var43 + var25 * var29 - var3;
         double var39 = var35 * var35 + var37 * var37;
         if (var39 <= var14) {
            var14 = var39;
            var41 = (var18 + var29) * this.ds;
         }
      }

      this.lastDistance = Math.sqrt(var14);
      return var41;
   }

   public double lastDistance() {
      return this.lastDistance;
   }
}
