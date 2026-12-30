package com.flpv.inbound.nuclear.model;

public final class PulseIgnition {
   private static final double CAL_CM2_PER_MJ_M2 = 23.884589662749594;
   public static final double SPREAD = 0.3;
   public static final double FLOOR = 5.9711474156873985 * Math.exp(-0.9299999999999999);

   private PulseIgnition() {
   }

   public static double share(double var0, PulseIgnition.Fuel var2) {
      return var0 > 0.0 && !Double.isInfinite(var2.threshold) ? normal(Math.log(var0 / var2.threshold) / 0.3) : 0.0;
   }

   static double normal(double var0) {
      double var2 = 1.0 / (1.0 + 0.2316419 * Math.abs(var0));
      double var4 = 0.3989422804014327 * Math.exp(-0.5 * var0 * var0);
      double var6 = var4 * var2 * (0.31938153 + var2 * (-0.356563782 + var2 * (1.781477937 + var2 * (-1.821255978 + var2 * 1.330274429))));
      return var0 >= 0.0 ? 1.0 - var6 : var6;
   }

   public static enum Fuel {
      LEAVES(0.25),
      PAPER(0.33),
      GRASS(0.38),
      FABRIC(1.0),
      SOLID(Double.POSITIVE_INFINITY);

      public final double threshold;

      private Fuel(double var3) {
         this.threshold = var3 * 23.884589662749594;
      }
   }
}
