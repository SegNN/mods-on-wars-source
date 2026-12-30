package com.flpv.vehicledmg.model;

public final class TireModel {
   private TireModel() {
   }

   public static TireModel.Result apply(TireModel.Spec var0, double var1, double var3) {
      if (var0 != null && !(var3 <= 0.0)) {
         boolean var5 = var1 >= var0.health;
         double var6 = var1 + var3;
         boolean var8 = var6 >= var0.health;
         return new TireModel.Result(var8, var8 && !var5, var6);
      } else {
         return new TireModel.Result(var0 != null && var1 >= var0.health, false, var1);
      }
   }

   public static double grip(TireModel.Spec var0, double var1) {
      if (var0 != null && !(var0.health <= 0.0)) {
         double var3 = Math.max(0.0, Math.min(1.0, var1 / var0.health));
         if (var3 >= 1.0) {
            return 0.45;
         } else if (var3 <= var0.leakFraction * 0.5) {
            return 1.0;
         } else {
            double var5 = (var3 - var0.leakFraction * 0.5) / (1.0 - var0.leakFraction * 0.5);
            return 1.0 - 0.45 * Math.max(0.0, Math.min(1.0, var5));
         }
      } else {
         return 1.0;
      }
   }

   public static final class Result {
      public final boolean flat;
      public final boolean becameFlat;
      public final double accumulated;

      Result(boolean var1, boolean var2, double var3) {
         this.flat = var1;
         this.becameFlat = var2;
         this.accumulated = var3;
      }
   }

   public static final class Spec {
      public double health = 40.0;
      public double leakFraction = 0.5;

      public Spec() {
      }

      public Spec(double var1, double var3) {
         this.health = var1;
         this.leakFraction = var3;
      }

      public TireModel.Spec copy() {
         return new TireModel.Spec(this.health, this.leakFraction);
      }
   }
}
