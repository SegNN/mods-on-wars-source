package com.flpv.inbound.nuclear.model;

public final class WaterModel {
   static final double RIPPLE_FROM = 1.5;
   static final double RIPPLE_FULL = 18.0;
   static final double SPRAY_FROM = 14.0;
   static final double SPRAY_FULL = 45.0;
   static final double FOAM_FROM = 25.0;
   static final double FOAM_FULL = 65.0;
   static final double SPRAY_LOW = 6.0;
   static final double SPRAY_HIGH = 45.0;
   public static final double SPRAY_LAG = 0.5;
   private static final double BAKER_KT = 23.0;
   static final double COLUMN_RADIUS = 300.0;
   static final double COLUMN_TOP = 1800.0;
   static final double COLUMN_RISE = 1.6;
   static final double SURFACE_COLUMN = 0.6;
   static final double COLUMN_WALL = 0.3;
   static final double COLUMN_FALL = 10.0;
   static final double COLUMN_FALL_SPAN = 25.0;
   static final double COLUMN_SHRINK = 0.4;
   static final double SHRINK_FROM = 7.4;
   static final double SHRINK_TO = 12.3;
   static final double CROWN_R = 1.4;
   static final double CROWN_H = 0.35;
   static final double SURGE_START = 8.0;
   static final double SURGE_RADIUS = 3000.0;
   static final double SURGE_TAU = 100.0;
   static final double SURGE_HEIGHT = 550.0;
   static final double SURGE_FADE = 240.0;
   static final double SURFACE_SURGE = 0.7;
   static final double WET_FULL = 0.15;
   static final double WET_NONE = 0.5;

   private WaterModel() {
   }

   public static double ripple(double var0) {
      return smooth(1.5, 18.0, var0);
   }

   public static double spray(double var0) {
      return smooth(14.0, 45.0, var0);
   }

   public static double foam(double var0) {
      return smooth(25.0, 65.0, var0);
   }

   public static double sprayHeight(double var0) {
      double var2 = spray(var0);
      return var2 <= 0.0 ? 0.0 : 6.0 + 39.0 * var2;
   }

   public static double darkness(double var0, double var2, double var4, double var6) {
      return var2 < 0.0 ? 0.0 : 0.6 * ripple(var0) * (0.3 + 0.7 * Math.exp(-var2 / var4)) * Math.exp(-var2 / var6);
   }

   public static double whitecaps(double var0, double var2, double var4) {
      return var2 < 0.0 ? 0.0 : 0.7 * foam(var0) * smooth(0.0, 8.0, var2) * Math.exp(-var2 / (var4 / 4.0));
   }

   public static double wetBurst(double var0, double var2) {
      double var4 = FireballModel.maxRadius(var2, true);
      return 1.0 - smooth(0.15 * var4, 0.5 * var4, var0);
   }

   static double bakerScale(double var0) {
      return Math.cbrt(Math.max(var0, 1.0E-12) / 23.0);
   }

   public static double columnRadius(double var0) {
      return 300.0 * bakerScale(var0);
   }

   public static double surgeReach(double var0) {
      return 2100.0 * bakerScale(var0);
   }

   public static double surgeTop(double var0) {
      return 385.0 * bakerScale(var0);
   }

   public static double columnWall(double var0) {
      return 0.3 * columnRadius(var0);
   }

   public static double columnTop(double var0, double var2) {
      return columnRise(var0, var2) * (1.0 - columnFall(var0, var2));
   }

   private static double columnRise(double var0, double var2) {
      if (var0 <= 0.0) {
         return 0.0;
      } else {
         double var4 = bakerScale(var2);
         return 1080.0 * var4 * (1.0 - Math.exp(-var0 / (1.6 * var4)));
      }
   }

   public static double columnFall(double var0, double var2) {
      double var4 = bakerScale(var2);
      return smooth(10.0 * var4, 35.0 * var4, var0);
   }

   public static WaterModel.Column column(double var0, double var2) {
      double var4 = columnTop(var0, var2);
      double var6 = columnFall(var0, var2);
      if (!(var4 <= 0.0) && !(var6 >= 1.0)) {
         double var8 = bakerScale(var2);
         double var10 = columnRadius(var2);
         double var12 = 0.5 * columnWall(var2);
         double var14 = smooth(7.4 * var8, 12.3 * var8, var0);
         double var16 = var10 * (1.0 - 0.4 * var14);
         double var18 = (1.0 - Math.exp(-var0 / (1.6 * var8))) * (1.0 - var14);
         double var20 = Math.max(0.35 * var10 * var18, var12);
         double var22 = var16 * (1.0 + 0.3999999999999999 * var18);
         return new WaterModel.Column(var16 - var12, var12, var4 - var20, var22, var20, 1.0 - var6);
      } else {
         return null;
      }
   }

   public static double columnShow(double var0, double var2) {
      return smooth(4.0, 20.0, var0 / FireballModel.secondMaximumSeconds(var2));
   }

   public static double surgeStart(double var0) {
      return 8.0 * bakerScale(var0);
   }

   public static double surgeRadius(double var0, double var2) {
      double var4 = bakerScale(var2);
      double var6 = var0 - surgeStart(var2);
      return var6 <= 0.0 ? 0.0 : columnRadius(var2) * 1.2 + 2100.0 * var4 * (1.0 - Math.exp(-var6 / (100.0 * var4)));
   }

   public static double surgeHeight(double var0, double var2) {
      double var4 = bakerScale(var2);
      double var6 = var0 - surgeStart(var2);
      return var6 <= 0.0 ? 0.0 : 385.0 * var4 * (0.25 + 0.75 * smooth(0.0, 60.0 * var4, var6));
   }

   public static double surgeDensity(double var0, double var2) {
      double var4 = bakerScale(var2);
      double var6 = var0 - surgeStart(var2);
      return var6 <= 0.0 ? 0.0 : smooth(0.0, 4.0 * var4, var6) * Math.exp(-var6 / (240.0 * var4));
   }

   static double smooth(double var0, double var2, double var4) {
      double var6 = Math.max(0.0, Math.min(1.0, (var4 - var0) / (var2 - var0)));
      return var6 * var6 * (3.0 - 2.0 * var6);
   }

   public record Column(double mid, double half, double wallTop, double crownR, double crownH, double water) {
      public double top() {
         return this.wallTop + this.crownH;
      }

      public double crownA() {
         return this.crownR - this.mid;
      }

      public double outer() {
         return Math.max(this.mid + this.half, this.crownR);
      }
   }
}
