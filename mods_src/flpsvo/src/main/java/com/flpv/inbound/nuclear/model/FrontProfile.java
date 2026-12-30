package com.flpv.inbound.nuclear.model;

public final class FrontProfile {
   public static final double SLOW_TO = 600.0;
   public static final double SLOW_FROM_MAX = 200.0;
   public static final double SOUND_SPEED = 17.15;
   private static final int NODES = 2000;
   private final double[] range;
   private final double[] time;
   private final double tail;

   private FrontProfile(double[] var1, double[] var2, double var3) {
      this.range = var1;
      this.time = var2;
      this.tail = var3;
   }

   public static double slowFrom(double var0) {
      return Math.min(2.0 * var0, 200.0);
   }

   public static FrontProfile of(ArrivalTable var0, double var1, double var3, double var5, double var7, double var9) {
      var9 = Math.max(0.1, Math.min(17.15, var9));
      double var11 = Math.max(600.0, var3 * 3.0);
      double var13 = Math.max(var7, var11) * 1.05;
      double[] var15 = new double[2001];
      double[] var16 = new double[2001];
      double var17 = speed(var0, var1, var3, var9);

      for (int var19 = 1; var19 <= 2000; var19++) {
         double var20 = var19 / 2000.0;
         var15[var19] = var13 * var20 * var20;
         double var22 = var15[var19] - var15[var19 - 1];
         double var24 = ticks(var0, var1, var15[var19]) - ticks(var0, var1, var15[var19 - 1]);
         double var26 = (var15[var19] + var15[var19 - 1]) * 0.5;
         double var28 = var26 > var5 ? 17.15 : (var9 >= 17.15 ? Double.POSITIVE_INFINITY : limit(var26, var3, var11, var17, var9));
         var16[var19] = var16[var19 - 1] + Math.max(var24, var22 / var28);
      }

      return new FrontProfile(var15, var16, var13 > var5 ? 17.15 : var9);
   }

   static double limit(double var0, double var2, double var4, double var6, double var8) {
      if (var0 <= var2) {
         return Double.POSITIVE_INFINITY;
      } else {
         double var10 = Math.min(1.0, (var0 - var2) / (var4 - var2));
         double var12 = var10 * var10 * (3.0 - 2.0 * var10);
         return var6 + (var8 - var6) * var12;
      }
   }

   private static double ticks(ArrivalTable var0, double var1, double var3) {
      return var0.arrivalSeconds(var3 / var1) * 20.0 * var1;
   }

   private static double speed(ArrivalTable var0, double var1, double var3, double var5) {
      double var7 = Math.max(0.5, var3 * 0.01);
      double var9 = ticks(var0, var1, var3 + var7) - ticks(var0, var1, Math.max(0.0, var3 - var7));
      return Math.max(var5, (var3 + var7 - Math.max(0.0, var3 - var7)) / Math.max(var9, 1.0E-9));
   }

   public double arrivalTicks(double var1) {
      if (var1 <= 0.0) {
         return 0.0;
      } else {
         return var1 >= this.range[2000] ? this.time[2000] + (var1 - this.range[2000]) / this.tail : interpolate(this.range, this.time, var1);
      }
   }

   public double radiusAt(double var1) {
      if (var1 <= 0.0) {
         return 0.0;
      } else {
         return var1 >= this.time[2000] ? this.range[2000] + (var1 - this.time[2000]) * this.tail : interpolate(this.time, this.range, var1);
      }
   }

   private static double interpolate(double[] var0, double[] var1, double var2) {
      int var4 = 0;
      int var5 = var0.length - 1;

      while (var5 - var4 > 1) {
         int var6 = var4 + var5 >>> 1;
         if (var0[var6] <= var2) {
            var4 = var6;
         } else {
            var5 = var6;
         }
      }

      double var8 = (var2 - var0[var4]) / (var0[var5] - var0[var4]);
      return var1[var4] + var8 * (var1[var5] - var1[var4]);
   }
}
