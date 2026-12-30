package com.flpv.inbound.nuclear.model;

public record FalloutModel(double yieldKt, double hobM, double windDirRad, double windSpeedMps) {
   public static final double PEAK_H1 = 100000.0;
   public static final double TRAIL_SCALE_M = 500.0;
   public static final double TRAIL_EXP = 2.1;
   public static final double REFERENCE_WIND = 6.666666666666666;
   private static final double GZ_PEAK = 0.5;
   private static final double GZ_RADIUS = 0.6;
   public static final double MIN_DECAY_HOURS = 0.5;
   public static final double DECAY_EXP = 1.2;
   private static final double MIN_WIND = 0.5;
   private static final double FIRST_ARRIVAL_MIN = 4.0;
   private static final double FIRST_ARRIVAL_EXP = 0.2;

   public double surfaceFraction() {
      double var1 = Solve.clamp(1.0 - this.hobM / FireballModel.maxRadius(this.yieldKt, false), 0.0, 1.0);
      return var1 * var1;
   }

   public double doseRateAtH1(double var1, double var3) {
      double var5 = this.surfaceFraction();
      if (var5 <= 0.0) {
         return 0.0;
      } else {
         double var7 = var1 * Math.cos(this.windDirRad) + var3 * Math.sin(this.windDirRad);
         double var9 = -var1 * Math.sin(this.windDirRad) + var3 * Math.cos(this.windDirRad);
         double var11 = FireballModel.maxRadius(this.yieldKt, true);
         double var13 = this.wind();
         double var15 = Math.pow(this.yieldKt / 15.0, 0.45) * var13 / 6.666666666666666;
         double var17 = 100000.0 * var5 * 6.666666666666666 / var13;
         double var19 = var7 >= 0.0 ? Math.pow(1.0 + var7 / (500.0 * var15), -2.1) : Math.exp(-var7 * var7 / (2.0 * var11 * var11));
         double var21 = 0.1 * Math.max(var7, 0.0) + var11;
         double var23 = var19 * Math.exp(-var9 * var9 / (2.0 * var21 * var21));
         double var25 = 0.6 * var11;
         double var27 = 0.5 * Math.exp(-(var1 * var1 + var3 * var3) / (2.0 * var25 * var25));
         return var17 * (var23 + var27);
      }
   }

   public double firstArrivalHours() {
      return 0.06666666666666667 * Math.pow(this.yieldKt, 0.2);
   }

   public double arrivalHours(double var1, double var3) {
      double var5 = var1 * Math.cos(this.windDirRad) + var3 * Math.sin(this.windDirRad);
      return Math.max(this.firstArrivalHours(), Math.max(var5, 0.0) / this.wind() / 3600.0);
   }

   public double doseRate(double var1, double var3, double var5) {
      if (var5 < this.arrivalHours(var1, var3)) {
         return 0.0;
      } else {
         double var7 = Math.max(var5, 0.5);
         return this.doseRateAtH1(var1, var3) * Math.pow(var7, -1.2);
      }
   }

   private double wind() {
      return Math.max(this.windSpeedMps, 0.5);
   }
}
