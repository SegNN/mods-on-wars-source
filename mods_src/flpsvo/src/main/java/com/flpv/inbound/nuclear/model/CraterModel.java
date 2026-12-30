package com.flpv.inbound.nuclear.model;

public final class CraterModel {
   public static final double CHARGE_D = 0.65;
   public static final double CHARGE_DEPTH = 0.25;
   private static final double RIM = 0.25;
   private static final double RIM_INNER = 0.8;

   private CraterModel() {
   }

   public static double radius(double var0, CraterModel.Soil var2) {
      return 23.0 * Math.pow(var0, 0.3) * var2.factor;
   }

   public static double depth(double var0, CraterModel.Soil var2) {
      return 7.7 * Math.pow(var0, 0.3) * var2.factor;
   }

   public static double profileDepth(double var0, double var2, CraterModel.Soil var4) {
      return bowl(var0, radius(var2, var4), depth(var2, var4));
   }

   public static double rimHeight(double var0, double var2, CraterModel.Soil var4) {
      return rim(var0, radius(var2, var4), depth(var2, var4));
   }

   public static double bowl(double var0, double var2, double var4) {
      if (var0 >= var2) {
         return 0.0;
      } else {
         double var6 = var0 / var2;
         return var4 * (1.0 - var6 * var6);
      }
   }

   public static double rim(double var0, double var2, double var4) {
      double var6 = 0.25 * var4;
      if (!(var0 <= 0.8 * var2) && !(var0 >= 2.0 * var2)) {
         double var8 = var0 < var2 ? (var0 - 0.8 * var2) / (0.19999999999999996 * var2) : (2.0 * var2 - var0) / var2;
         return var6 * var8 * var8;
      } else {
         return 0.0;
      }
   }

   public static double chargeRadius(double var0, CraterModel.Soil var2) {
      return var0 <= 0.0 ? 0.0 : 0.325 * Math.cbrt(var0) * var2.factor;
   }

   public static double chargeDepth(double var0, CraterModel.Soil var2) {
      return 0.5 * chargeRadius(var0, var2);
   }

   public static double chargeVolume(double var0, CraterModel.Soil var2) {
      double var3 = chargeRadius(var0, var2);
      return (Math.PI / 2) * var3 * var3 * chargeDepth(var0, var2);
   }

   public static boolean formsCrater(double var0, double var2) {
      return var0 <= 0.1 * FireballModel.maxRadius(var2, true);
   }

   public static enum Soil {
      DRY(1.0),
      ROCK(0.7),
      WET(1.3);

      final double factor;

      private Soil(double var3) {
         this.factor = var3;
      }
   }
}
