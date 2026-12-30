package com.flpv.inbound.nuclear.model;

public record BlackRainModel(double yieldKt, double fireRadiusM, double windDirRad, double windSpeedMps, double airShare) {
   public static final double COMPRESSION = 15.0;
   public static final double START_S = 1200.0;
   public static final double END_S = 6600.0;
   public static final double DRIFT_S = 7200.0;
   public static final double SPREAD = 0.2;
   public static final double RAIN_H1 = 2.0;
   private static final double MIN_WIND = 0.5;

   public double startSeconds(double var1, double var3) {
      if (this.fireRadiusM <= 0.0) {
         return Double.POSITIVE_INFINITY;
      } else {
         double var5 = var1 * Math.cos(this.windDirRad) + var3 * Math.sin(this.windDirRad);
         double var7 = -var1 * Math.sin(this.windDirRad) + var3 * Math.cos(this.windDirRad);
         double var9 = Math.max(0.0, var5 - this.fireRadiusM);
         boolean var11 = var5 < 0.0 ? var5 * var5 + var7 * var7 <= this.fireRadiusM * this.fireRadiusM : Math.abs(var7) <= this.fireRadiusM + 0.2 * var5;
         return var11 && !(var9 > this.wind() * 7200.0) ? (1200.0 + var9 / this.wind()) / 15.0 : Double.POSITIVE_INFINITY;
      }
   }

   public static double durationSeconds() {
      return 360.0;
   }

   public boolean raining(double var1, double var3, double var5) {
      double var7 = this.startSeconds(var1, var3);
      return var5 >= var7 && var5 < var7 + durationSeconds();
   }

   public double endSeconds() {
      return this.fireRadiusM <= 0.0 ? 0.0 : 920.0;
   }

   public double depositH1(double var1, double var3, double var5) {
      if (!(this.airShare <= 0.0) && !(var5 < this.startSeconds(var1, var3))) {
         double var7 = var1 * Math.cos(this.windDirRad) + var3 * Math.sin(this.windDirRad);
         double var9 = -var1 * Math.sin(this.windDirRad) + var3 * Math.cos(this.windDirRad);
         double var11 = Math.max(0.0, var7 - this.fireRadiusM);
         double var13 = 0.5 * (this.fireRadiusM + 0.2 * Math.max(0.0, var7));
         return 2.0 * this.yieldKt / 15.0 * this.airShare * Math.exp(-var11 / (this.wind() * 7200.0 / 3.0)) * Math.exp(-var9 * var9 / (2.0 * var13 * var13));
      } else {
         return 0.0;
      }
   }

   private double wind() {
      return Math.max(this.windSpeedMps, 0.5);
   }
}
