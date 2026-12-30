package com.flpv.inbound.util;

public record Wind(double direction, double speed) {
   public static final double REFERENCE = 1000.0;
   static final double FLOOR = 1.0;
   static final long DAY = 24000L;
   static final double SLOWEST = 5.0;
   static final double SPREAD = 10.0;

   public static Wind at(long var0) {
      long var2 = Math.floorDiv(var0, 24000L);
      double var4 = (var0 - var2 * 24000L) / 24000.0;
      double var6 = var4 * var4 * (3.0 - 2.0 * var4);
      double var8 = angle(var2);
      double var10 = angle(var2 + 1L);
      double var12 = speed(var2);
      double var14 = speed(var2 + 1L);
      double var16 = var12 * Math.cos(var8) * (1.0 - var6) + var14 * Math.cos(var10) * var6;
      double var18 = var12 * Math.sin(var8) * (1.0 - var6) + var14 * Math.sin(var10) * var6;
      return new Wind(Math.atan2(var18, var16), Math.sqrt(var16 * var16 + var18 * var18));
   }

   public double at(double var1, double var3) {
      double var5 = Math.max(1.0, Math.min(var1, 1000.0));
      return this.speed * Math.pow(var5 / 1000.0, var3);
   }

   public double x() {
      return Math.cos(this.direction);
   }

   public double z() {
      return Math.sin(this.direction);
   }

   private static double angle(long var0) {
      return unit(mix(var0, -7046029254386353131L)) * 2.0 * Math.PI;
   }

   private static double speed(long var0) {
      return 5.0 + 10.0 * unit(mix(var0, -3335678366873096957L));
   }

   private static double unit(long var0) {
      return (var0 >>> 11) * 1.110223E-16F;
   }

   private static long mix(long var0, long var2) {
      long var4 = var0 * -4658895280553007687L + var2;
      var4 = (var4 ^ var4 >>> 30) * -4658895280553007687L;
      var4 = (var4 ^ var4 >>> 27) * -7723592293110705685L;
      return var4 ^ var4 >>> 31;
   }
}
