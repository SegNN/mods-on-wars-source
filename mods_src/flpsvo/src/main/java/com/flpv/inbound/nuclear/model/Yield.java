package com.flpv.inbound.nuclear.model;

public enum Yield {
   TACTICAL(1.0, "tactical"),
   HIROSHIMA(15.0, "hiroshima");

   private final double kt;
   private final String key;

   private Yield(double var3, String var5) {
      this.kt = var3;
      this.key = "inbound.yield." + var5;
   }

   public double kt() {
      return this.kt;
   }

   public String key() {
      return this.key;
   }

   public static double optimalBurstHeight(double var0) {
      return 240.0 * Math.cbrt(var0);
   }
}
