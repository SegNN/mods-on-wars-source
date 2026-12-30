package com.flpv.inbound.nuclear.model;

import net.minecraft.util.Mth;

public final class FuelFireball {
   public static final double SURFACE_POWER = 275000.0;
   private static final double J_PER_CAL_CM2 = 41868.0;
   public static final double POOL_SHARE = 0.25;
   static final int SWEEP_STEPS = 24;

   private FuelFireball() {
   }

   public static double ballKg(double var0) {
      return Math.max(0.0, var0) * 0.75;
   }

   public static double diameter(double var0) {
      return var0 <= 0.0 ? 0.0 : 5.8 * Math.cbrt(var0);
   }

   public static double seconds(double var0) {
      return var0 <= 0.0 ? 0.0 : 0.45 * Math.cbrt(var0);
   }

   public static double exposure(double var0) {
      return 275000.0 * seconds(var0) / 41868.0;
   }

   public static double radius(double var0, double var2, double var4) {
      return var4 >= 0.0 && var4 < var2 ? 0.5 * var0 * Math.min(1.0, Math.sqrt(var4 / (0.2 * var2))) : 0.0;
   }

   public static double onGround(double var0, double var2) {
      return var0 <= 0.0 ? 0.0 : 0.45 * var0 * Mth.clamp(1.0 - var2 / var0, 0.0, 1.0);
   }

   public static double lift(double var0, double var2, double var4, double var6) {
      return var0 <= 0.0 ? 0.0 : (0.75 * var0 - onGround(0.5 * var0, var6)) * Math.min(1.0, var4 / Math.max(var2, 1.0E-6));
   }

   public static double height(double var0, double var2, double var4, double var6) {
      double var8 = radius(var0, var2, var4);
      return var8 <= 0.0 ? 0.0 : onGround(var8, var6) + lift(var0, var2, var4, var6);
   }

   public record Sweep(double[] x, double[] y, double[] z, double[] r, double dt) {
      public static FuelFireball.Sweep of(double var0, double var2, double var4, double var6, double var8) {
         double var10 = FuelFireball.diameter(var0);
         double var12 = FuelFireball.seconds(var0);
         double var14 = var12 / 24.0;
         double[] var16 = new double[24];
         double[] var17 = new double[24];
         double[] var18 = new double[24];
         double[] var19 = new double[24];
         double var20 = 0.0;

         for (int var22 = 0; var22 < 24 && var12 > 0.0; var22++) {
            double var23 = (var22 + 0.5) * var14;
            double var25 = FuelFireball.height(var10, var12, var23, var2);
            var20 += Math.pow(Math.max(FuelFireball.height(var10, var12, var22 * var14, var2) + var2, 1.0) / 10.0, var8) * 0.5 * var14;
            var16[var22] = var4 * var20;
            var18[var22] = var6 * var20;
            var17[var22] = var25;
            var19[var22] = FuelFireball.radius(var10, var12, var23);
            var20 += Math.pow(Math.max(var25 + var2, 1.0) / 10.0, var8) * 0.5 * var14;
         }

         return new FuelFireball.Sweep(var16, var17, var18, var19, var14);
      }

      public double exposure(double var1, double var3, double var5) {
         double var7 = 0.0;

         for (int var9 = 0; var9 < this.r.length; var9++) {
            if (!(this.r[var9] <= 0.0)) {
               double var10 = var1 - this.x[var9];
               double var12 = var3 - this.y[var9];
               double var14 = var5 - this.z[var9];
               double var16 = var10 * var10 + var12 * var12 + var14 * var14;
               double var18 = this.r[var9] * this.r[var9];
               var7 += var16 <= var18 ? 1.0 : var18 / var16;
            }
         }

         return 275000.0 * var7 * this.dt / 41868.0;
      }
   }
}
