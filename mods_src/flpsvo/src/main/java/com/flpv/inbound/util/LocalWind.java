package com.flpv.inbound.util;

import net.minecraft.util.Mth;

public record LocalWind(double ground, double base, double canopy, double displacement, double roughness, double attenuation, double hill, double hillLength) {
   public static final double OPEN_Z0 = 0.03;
   public static final LocalWind OPEN = new LocalWind(Double.NaN, 0.0, 0.0, 0.0, 0.03, 0.0, 0.0, 1.0);
   static final int STEP = 2;
   static final int RADIUS = 32;
   static final int GROUND_WINDOW = 25;
   static final double OBSTACLE = 2.0;
   static final double BLEND = 3.0;
   static final double A = 4.43;
   static final double CD = 1.2;
   static final double KAPPA = 0.4;
   static final double ATTENUATION = 9.6;
   static final double FRONTAL_MAX = 0.33;
   static final double[] HILL_RINGS = new double[]{16.0, 32.0, 64.0, 128.0};
   static final int SPOKES = 16;
   static final double HILL_B = 1.6;
   static final double HILL_A = 4.0;
   static final double HILL_SLOPE = 0.5;
   static final double HILL_LOW = -0.5;

   public static LocalWind of(LocalWind.Heights var0, double var1, double var3, double var5, double var7) {
      int var9 = (int)Math.floor(var1);
      int var10 = (int)Math.floor(var3);
      byte var11 = 6;
      byte var12 = 33;
      int var13 = var12 + 4 * var11;
      double[][] var14 = new double[var13][var13];

      for (int var15 = 0; var15 < var13; var15++) {
         for (int var16 = 0; var16 < var13; var16++) {
            var14[var15][var16] = var0.at(var9 + (var15 - var13 / 2) * 2, var10 + (var16 - var13 / 2) * 2);
         }
      }

      double[][] var61 = opening(var14, var11);
      int var62 = var13 / 2;
      double var17 = var61[var62][var62];
      if (Double.isNaN(var17)) {
         return OPEN;
      } else {
         int var19 = (int)Math.round(var5);
         int var20 = (int)Math.round(var7);
         int var21 = 0;
         int var22 = 0;
         double var23 = 0.0;
         double var25 = 0.0;

         for (int var27 = 2 * var11; var27 < 2 * var11 + var12; var27++) {
            for (int var28 = 2 * var11; var28 < 2 * var11 + var12; var28++) {
               double var29 = obstacle(var14, var61, var27, var28);
               if (!Double.isNaN(var29)) {
                  var21++;
                  if (var29 > 0.0) {
                     var22++;
                     var23 += var29;
                  }

                  double var31 = obstacle(var14, var61, var27 - var19, var28 - var20);
                  if (!Double.isNaN(var31) && var29 > var31) {
                     var25 += var29 - var31;
                  }
               }
            }
         }

         double var63 = 0.0;
         double var64 = 0.0;
         double var65 = 0.03;
         double var33 = 0.0;
         if (var21 >= var12 * var12 / 4 && var22 > 0) {
            double var35 = (double)var22 / var21;
            double var37 = var25 / (var21 * 2.0);
            double var39 = var23 / var22;
            double var41 = 1.0 + Math.pow(4.43, -var35) * (var35 - 1.0);
            double var43 = (1.0 - var41) * Math.exp(-1.0 / Math.sqrt(3.749999999999999 * (1.0 - var41) * Math.max(var37, 1.0E-6)));
            if (var43 * var39 > 0.03) {
               var63 = var39;
               var64 = var41 * var39;
               var65 = var43 * var39;
               var33 = 9.6 * Math.min(var37, 0.33);
            }
         }

         double var66 = var14[var62][var62];
         double var67 = Double.isNaN(var66) ? 0.0 : Math.max(0.0, var66 - var17);
         double var68 = coarse(var0, var9, var10);
         double var69 = 0.0;
         double var70 = 1.0;
         double var45 = 0.0;
         if (!Double.isNaN(var68)) {
            for (double var50 : HILL_RINGS) {
               double var52 = 0.0;
               int var54 = 0;

               for (int var55 = 0; var55 < 16; var55++) {
                  double var56 = (Math.PI * 2) * var55 / 16.0;
                  double var58 = coarse(var0, (int)Math.floor(var1 + var50 * Math.cos(var56)), (int)Math.floor(var3 + var50 * Math.sin(var56)));
                  if (!Double.isNaN(var58)) {
                     var52 += var58;
                     var54++;
                  }
               }

               if (var54 >= 8) {
                  double var71 = var50 / 2.0;
                  double var57 = Math.max(-0.5, 1.6 * Mth.clamp((var68 - var52 / var54) / var71, -0.5, 0.5));
                  double var59 = Math.abs(var57) * Math.exp(-40.0 / var71);
                  if (var59 > var45) {
                     var45 = var59;
                     var69 = var57;
                     var70 = var71;
                  }
               }
            }
         }

         return new LocalWind(var17, var67, var63, var64, var65, var33, var69, var70);
      }
   }

   private static double obstacle(double[][] var0, double[][] var1, int var2, int var3) {
      if (var2 >= 0 && var3 >= 0 && var2 < var0.length && var3 < var0.length) {
         double var4 = var0[var2][var3] - var1[var2][var3];
         if (Double.isNaN(var4)) {
            return Double.NaN;
         } else {
            return var4 >= 2.0 ? var4 : 0.0;
         }
      } else {
         return Double.NaN;
      }
   }

   static double[][] opening(double[][] var0, int var1) {
      return filter(filter(var0, var1, true), var1, false);
   }

   private static double[][] filter(double[][] var0, int var1, boolean var2) {
      int var3 = var0.length;
      double[][] var4 = new double[var3][var3];
      double[][] var5 = new double[var3][var3];
      double[] var6 = new double[var3];
      double[] var7 = new double[var3];

      for (int var8 = 0; var8 < var3; var8++) {
         run(var0[var8], var4[var8], var1, var2);
      }

      for (int var10 = 0; var10 < var3; var10++) {
         for (int var9 = 0; var9 < var3; var9++) {
            var6[var9] = var4[var9][var10];
         }

         run(var6, var7, var1, var2);

         for (int var11 = 0; var11 < var3; var11++) {
            var5[var11][var10] = var7[var11];
         }
      }

      return var5;
   }

   static void run(double[] var0, double[] var1, int var2, boolean var3) {
      int var4 = var0.length;
      int var5 = 2 * var2 + 1;
      double var6 = var3 ? Double.POSITIVE_INFINITY : Double.NEGATIVE_INFINITY;
      double[] var8 = new double[var4];
      double[] var9 = new double[var4];

      for (int var10 = 0; var10 < var4; var10++) {
         double var11 = Double.isNaN(var0[var10]) ? var6 : var0[var10];
         var8[var10] = var10 % var5 == 0 ? var11 : (var3 ? Math.min(var8[var10 - 1], var11) : Math.max(var8[var10 - 1], var11));
      }

      for (int var15 = var4 - 1; var15 >= 0; var15--) {
         double var17 = Double.isNaN(var0[var15]) ? var6 : var0[var15];
         var9[var15] = var15 != var4 - 1 && (var15 + 1) % var5 != 0 ? (var3 ? Math.min(var9[var15 + 1], var17) : Math.max(var9[var15 + 1], var17)) : var17;
      }

      for (int var16 = 0; var16 < var4; var16++) {
         int var18 = Math.max(0, var16 - var2);
         int var12 = Math.min(var4 - 1, var16 + var2);
         double var13;
         if (var18 / var5 != var12 / var5) {
            var13 = var3 ? Math.min(var9[var18], var8[var12]) : Math.max(var9[var18], var8[var12]);
         } else {
            var13 = var18 % var5 == 0 ? var8[var12] : var9[var18];
         }

         var1[var16] = Double.isInfinite(var13) ? Double.NaN : var13;
      }
   }

   private static double coarse(LocalWind.Heights var0, int var1, int var2) {
      double var3 = Double.NaN;
      int[][] var5 = new int[][]{{0, 0}, {4, 0}, {-4, 0}, {0, 4}, {0, -4}};

      for (int[] var9 : var5) {
         double var10 = var0.at(var1 + var9[0], var2 + var9[1]);
         if (!Double.isNaN(var10) && (Double.isNaN(var3) || var10 < var3)) {
            var3 = var10;
         }
      }

      return var3;
   }

   public double factor(double var1) {
      return this.factor(var1, this.base);
   }

   public double overGround(double var1) {
      return this.factor(var1, 0.0);
   }

   private double factor(double var1, double var3) {
      double var5 = Math.max(1.0, var1);
      double var7 = Math.max(1.0, var1 + var3);
      double var9 = Math.log(var7 / 0.03);
      double var11 = 3.0 * this.canopy;
      if (this.canopy > 0.0 && var7 < var11) {
         double var13 = Math.max(var7, this.canopy);
         var9 = Math.log(var11 / 0.03) * Math.log((var13 - this.displacement) / this.roughness) / Math.log((var11 - this.displacement) / this.roughness);
         if (var7 < this.canopy) {
            var9 *= Math.exp(this.attenuation * (var7 / this.canopy - 1.0));
         }
      }

      double var15 = var9 / Math.log(var5 / 0.03);
      if (this.hill != 0.0) {
         var15 *= 1.0 + this.hill * Math.exp(-4.0 * var7 / this.hillLength);
      }

      return var15;
   }

   public LocalWind from(double var1) {
      return new LocalWind(
         this.ground,
         Double.isNaN(this.ground) ? 0.0 : Math.max(0.0, var1 - this.ground),
         this.canopy,
         this.displacement,
         this.roughness,
         this.attenuation,
         this.hill,
         this.hillLength
      );
   }

   public double above(double var1) {
      return var1 - (Double.isNaN(this.ground) ? 63.0 : this.ground);
   }

   public String key() {
      return Math.round(50.0 * this.factor(2.0)) + ":" + Math.round(50.0 * this.factor(10.0)) + ":" + Math.round(50.0 * this.factor(40.0));
   }

   @FunctionalInterface
   public interface Heights {
      double at(int var1, int var2);
   }
}
