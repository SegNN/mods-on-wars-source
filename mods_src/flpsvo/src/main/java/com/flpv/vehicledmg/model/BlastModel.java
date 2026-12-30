package com.flpv.vehicledmg.model;

public final class BlastModel {
   public static final double DAMAGE_PER_RADIUS = 16.0;

   private BlastModel() {
   }

   public static double reach(double var0) {
      return Math.max(1.0, var0 * 2.0);
   }

   public static double falloff(double var0, double var2) {
      double var4 = reach(var0);
      if (var2 >= var4) {
         return 0.0;
      } else {
         double var6 = 1.0 - Math.max(0.0, var2) / var4;
         return var6 * var6;
      }
   }

   public static BlastModel.Result evaluate(ClassProfile var0, AmmoSpec var1, double var2, double var4, double var6, double var8) {
      double var10 = var4 > 0.0 ? var4 : 16.0 * var2;
      double var12 = falloff(var2, var6);
      double var14 = var10 * var12 * var0.blastFactor * var1.hullEffectiveness;
      if (var1.minHullFraction > 0.0) {
         var14 = Math.max(var14, var1.minHullFraction * var8 * var0.ordnanceVulnerability * var12 * var0.blastFactor);
      }

      return new BlastModel.Result(var14, var12, reach(var2));
   }

   public static double component(double var0, double var2, double var4) {
      return var0 * var2 * var4;
   }

   public static double chainLimited(double var0, double var2, double var4, ExplosionSpec var6) {
      double var7 = var0 * var6.vehicleFactor;
      var7 = Math.min(var7, var6.chainDamageCap * var4);
      double var9 = var4 - 1.0 - var2;
      return Math.max(0.0, Math.min(var7, var9));
   }

   public static final class Result {
      public final double hull;
      public final double falloff;
      public final double reach;

      Result(double var1, double var3, double var5) {
         this.hull = var1;
         this.falloff = var3;
         this.reach = var5;
      }
   }
}
