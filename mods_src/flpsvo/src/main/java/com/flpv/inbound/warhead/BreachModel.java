package com.flpv.inbound.warhead;

public final class BreachModel {
   public static final double UNTAMPED = 1.8;
   public static final double TAMPED = 1.0;
   static final double TNT_DENSITY = 1650.0;

   private BreachModel() {
   }

   public static double chargeRadius(double var0) {
      return Math.cbrt(3.0 * Math.max(var0, 0.0) / 20734.511513692636);
   }

   public static enum Material {
      EARTH(false, new double[0], 1.12),
      POOR(false, new double[]{1.5}, 5.13, 4.64),
      ROCK(true, new double[]{0.3, 1.0, 1.5, 2.0}, 14.09, 7.69, 6.41, 5.13, 4.32),
      DENSE(true, new double[]{0.3, 1.0, 1.5, 2.0}, 18.26, 9.93, 8.33, 6.57, 5.61),
      REINFORCED(true, new double[]{0.3, 1.0, 1.5, 2.0}, 28.19, 15.38, 12.81, 10.09, 8.65);

      private final double[] bounds;
      private final boolean firstInclusive;
      private final double[] factor;

      private Material(boolean var3, double[] var4, double... var5) {
         if (var5.length != var4.length + 1) {
            throw new IllegalArgumentException("step count does not match factor count");
         } else {
            this.bounds = var4;
            this.factor = var5;
            this.firstInclusive = var3;
         }
      }

      public double factor(double var1) {
         int var3 = 0;

         while (var3 < this.bounds.length && (var3 == 0 && this.firstInclusive ? var1 > this.bounds[var3] : var1 >= this.bounds[var3])) {
            var3++;
         }

         return this.factor[var3];
      }

      public double charge(double var1, double var3) {
         return var1 * var1 * var1 * this.factor(var1) * var3;
      }

      public double radius(double var1, double var3) {
         if (var1 > 0.0 && var3 > 0.0) {
            double var5 = 0.0;

            for (int var7 = 0; var7 < this.factor.length; var7++) {
               double var8 = var7 == 0 ? 0.0 : this.bounds[var7 - 1];
               double var10 = var7 < this.bounds.length ? this.bounds[var7] : Double.POSITIVE_INFINITY;
               double var12 = Math.cbrt(var1 / (this.factor[var7] * var3));
               if (!(var12 < var8)) {
                  var5 = Math.max(var5, Math.min(var12, var10));
               }
            }

            return var5;
         } else {
            return 0.0;
         }
      }
   }
}
