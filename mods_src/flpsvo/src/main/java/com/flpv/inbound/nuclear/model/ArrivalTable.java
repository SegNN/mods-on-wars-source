package com.flpv.inbound.nuclear.model;

public final class ArrivalTable {
   private static final int NODES = 1000;
   private static final double FIRST_NODE_M = 1.0;
   private final double[] range;
   private final double[] time;

   private ArrivalTable(double[] var1, double[] var2) {
      this.range = var1;
      this.time = var2;
   }

   public static ArrivalTable of(double var0, double var2, double var4) {
      double var6 = Math.max(0.0, var2);
      double var8 = Math.max(var4, 2.0);
      double[] var10 = new double[1001];
      double[] var11 = new double[1001];
      double var12 = Math.log(var8 / 1.0) / 999.0;
      double var14 = var6 <= 0.0 ? 1.0 : HobBlast.arrivalSeconds(0.0, var6, var0) / HobBlast.freeAirArrivalSeconds(var6, var0);

      for (int var16 = 1; var16 <= 1000; var16++) {
         var10[var16] = 1.0 * Math.exp(var12 * (var16 - 1));
         var11[var16] = var10[var16] < var6
            ? HobBlast.freeAirArrivalSeconds(var10[var16], var0) * var14
            : HobBlast.arrivalSeconds(Math.sqrt(var10[var16] * var10[var16] - var6 * var6), var6, var0);
         var11[var16] = Math.max(var11[var16], var11[var16 - 1] + 1.0E-12);
      }

      return new ArrivalTable(var10, var11);
   }

   public double maxRange() {
      return this.range[1000];
   }

   public double arrivalSeconds(double var1) {
      if (var1 <= 0.0) {
         return 0.0;
      } else {
         return var1 >= this.range[1000] ? this.time[1000] + (var1 - this.range[1000]) / 343.0 : interpolate(this.range, this.time, var1);
      }
   }

   public double radiusAt(double var1) {
      if (var1 <= 0.0) {
         return 0.0;
      } else {
         return var1 >= this.time[1000] ? this.range[1000] + (var1 - this.time[1000]) * 343.0 : interpolate(this.time, this.range, var1);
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
