package com.flpv.inbound.nuclear.model;

import org.jetbrains.annotations.Nullable;

public final class MushroomModel {
   public static final double AMBIENT_K = 288.0;
   static final double CORE_COOLING = 0.27;
   static final double ROLL_UP = 2.5;
   static final double G = 9.81;
   public static final double RING = 0.55;
   static final double WATER = 5.0E-4;
   static final double DROP_RADIUS = 1.0E-5;
   static final double WATER_DENSITY = 1000.0;
   public static final double DROP_SIGMA = 0.075;
   static final double NOX_PER_KT = 1.0E29;
   static final double NO2_SHARE = 0.1;
   public static final double[] NO2_CROSS = new double[]{5.74E-24, 1.33E-23, 4.64E-23};
   static final double TAU_SKIRT = 2.0;
   public static final double DUST_SETTLE_AIR = 90.0;
   public static final double DUST_SETTLE_SURFACE = 240.0;
   private static final double[] STEM_Y = new double[]{20.0, 1000.0, 10000.0};
   private static final double[] STEM_SHARE = new double[]{0.28, 0.18, 0.1};
   static final double BALL_STEM = 0.16;
   static final double DUST_BASE = 0.376;
   static final double RICHARDSON = 0.5;
   static final double DISSIPATION = 0.004;
   public static final double EDGE_HEAT = 0.35;
   public static final double SKIN = 0.2571428571428572;
   static final double BALL_BILLOWS = 0.3;
   static final int CHURN_NODES = 256;
   public static final double STEM_INFLOW = 0.3;

   private MushroomModel() {
   }

   public static double lifeSeconds(double var0) {
      return CloudModel.stabilizationSeconds(var0) + dispersalSeconds(var0);
   }

   public static double dispersalSeconds(double var0) {
      double var2 = CloudModel.capRadius(var0);
      return Math.cbrt(var2 * var2 / 0.002);
   }

   public static double rollUpSeconds(double var0, boolean var2) {
      return 2.5 * Math.sqrt(FireballModel.maxRadius(var0, var2) / 9.81);
   }

   public static double rollUp(double var0, double var2, boolean var4) {
      double var5 = rollUpSeconds(var2, var4);
      return smooth(0.25 * var5, var5, var0);
   }

   public static double edgeShare(double var0, double var2, boolean var4) {
      return 1.0 - 0.65 * rollUp(var0, var2, var4);
   }

   public static double billows(double var0, double var2, boolean var4) {
      return 0.3 + 0.7 * rollUp(var0, var2, var4);
   }

   public static double edgeTemperature(double var0, double var2, boolean var4) {
      return 288.0 + (coreTemperature(var0, var2, var4) - 288.0) * edgeShare(var0, var2, var4);
   }

   public static double coreTemperature(double var0, double var2, boolean var4) {
      double var5 = rollUpSeconds(var2, var4);
      if (var0 <= var5) {
         return FireballModel.temperature(var0, var2);
      } else {
         double var7 = FireballModel.temperature(var5, var2) - 288.0;
         return 288.0 + var7 * Math.pow(var0 / var5, -0.27);
      }
   }

   public static double light(MushroomModel.Shape var0, double var1, boolean var3, double var4) {
      double var6 = var0.capR();
      return BlackBody.luminance(edgeTemperature(var0.t(), var1, var3)) * var6 * var6 / Math.max(var4 * var4, var6 * var6);
   }

   public static double capVolume(MushroomModel.Shape var0) {
      return volume(var0.capR(), var0.top() - var0.capBottom());
   }

   private static double volume(double var0, double var2) {
      return (Math.PI * 2.0 / 3.0) * var0 * var0 * var2;
   }

   public static double capAbsorption(MushroomModel.Shape var0, int var1) {
      return var0.capNo2() * NO2_CROSS[var1];
   }

   public static double soil(double var0, double var2, boolean var4) {
      if (var4) {
         return 1.0;
      } else {
         double var5 = FireballModel.maxRadius(var0, false);
         return 1.0 - smooth(var5, 2.0 * var5, Math.max(0.0, var2));
      }
   }

   public static MushroomModel.Shape shape(double var0, double var2, double var4, boolean var6, double var7) {
      return shape(var0, var2, var4, var6, var7, StemDust.of(var2, var4, var6, 20000.0));
   }

   public static MushroomModel.Shape shape(double var0, double var2, double var4, boolean var6, double var7, @Nullable StemDust var9) {
      if (var0 <= 0.0) {
         return null;
      } else {
         double var10 = CloudModel.stabilizationSeconds(var2);
         double var12 = clamp(2.0 * (1.0 - Math.max(0.0, var0 - var10) / dispersalSeconds(var2)), 0.0, 1.0);
         if (var12 <= 0.0) {
            return null;
         } else {
            double var14 = Math.max(0.0, var4);
            double var16 = FireballModel.maxRadius(var2, var6);
            double var18 = CloudModel.start(var14, var2, var6);
            double var20 = CloudModel.end(var14, var2, var6);
            double var22 = CloudModel.top(var0, var14, var2, var6);
            double var24 = Math.max(var14, CloudModel.capBottom(var0, var14, var2, var6));
            double var26 = clamp((var22 - var18) / Math.max(1.0, var20 - var18), 0.0, 1.0);
            double var28 = 1.0 + 0.25 * clamp((var0 - var10) / var10, 0.0, 2.0);
            double var30 = (var16 * 1.1 + (CloudModel.capRadius(var2) - var16 * 1.1) * Math.pow(var26, 0.8)) * var28;
            double var32 = Math.max(var16, Math.min(var22 - var24, var30 * 0.9));
            var24 = Math.max(var14, var22 - var32);
            var22 = var24 + var32;
            double var34 = rollUp(var0, var2, var6);
            double var36 = FireballModel.radius(var0, var2, var6);
            double var38 = FireballModel.centreHeight(var0, var14, var2, var6);
            var30 = lerp(var36, var30, var34);
            var24 = lerp(var38 - var36, var24, var34);
            var32 = lerp(2.0 * var36, var32, var34);
            var22 = var24 + var32;
            double var40 = lerp(var38, var24 + 0.45 * var32, var34);
            double var42 = 0.55 * var30 * var34;
            double var44 = var30 - var42;
            double var46 = lerp(var36, 0.4 * var32, var34);
            double var48 = 0.6 * var30 * Math.sqrt(Math.max(var34, 0.05));
            double var50 = 0.35 * var32;
            double var52 = lerp(var38, var24 + 0.6 * var32, var34);
            double var54 = var0 / FireballModel.secondMaximumSeconds(var2);
            double var56 = 0.075 * var34 * var12 / (var28 * var28);
            double var58 = 1.0E28 * var2 * var12 / Math.max(volume(var30, var32), 1.0);
            double var60 = var30 * lerp(0.16, stemShare(var2), var34);
            double var62 = var14 <= var16 ? var24 + 0.3 * var32 : (var9 == null ? 0.0 : Math.min(var24 + 0.3 * var32, var9.top(var0)));
            double var64 = var9 == null ? 0.0 : var9.tau(var0, var60) * smooth(4.0, 20.0, var54);
            double var66 = var14 <= var16 ? 12.0 * smooth(2.0, 6.0, var0) * Math.exp(-Math.max(0.0, var0 - var10) / Math.max(20.0, var10)) : 0.0;
            double var68 = Math.max(var64, var66) * var12;
            double var70 = Math.exp(-Math.max(0.0, var0 - var10 * 0.1) / (var14 <= var16 ? 240.0 : 90.0));
            double var72 = Math.min(Math.max(0.0, var7), var30 * 0.7);
            double var74 = 0.6 * var72;
            double var76 = Math.max(1.0, 0.25 * var72);
            double var78 = Math.max(1.0, Math.min(var24 * 0.12, 350.0 * Math.cbrt(var2 / 15.0)) * smooth(0.0, 30.0, var0));
            double var80 = var72 <= 0.0 ? 0.0 : 2.0 * smooth(0.5, 3.0, var0) * (var14 <= var16 * 4.0 ? 1.0 : 0.5) * var70 * var12;
            return new MushroomModel.Shape(
               var0,
               var12,
               var22,
               var24,
               var40,
               var30,
               var42,
               var44,
               var46,
               var52,
               var48,
               var50,
               var56,
               var58,
               var62,
               var60,
               var68,
               var70,
               var74,
               var76,
               var78,
               var80,
               var20
            );
         }
      }
   }

   public static double stemShare(double var0) {
      if (var0 <= STEM_Y[0]) {
         return STEM_SHARE[0];
      } else {
         for (int var2 = 1; var2 < STEM_Y.length; var2++) {
            if (var0 <= STEM_Y[var2]) {
               double var3 = Math.log(var0 / STEM_Y[var2 - 1]) / Math.log(STEM_Y[var2] / STEM_Y[var2 - 1]);
               return STEM_SHARE[var2 - 1] + (STEM_SHARE[var2] - STEM_SHARE[var2 - 1]) * var3;
            }
         }

         return STEM_SHARE[STEM_SHARE.length - 1];
      }
   }

   public static double dustFlare(MushroomModel.Shape var0) {
      return Math.max(0.0, 0.376 * var0.capR() - stemRadius(0.0, var0.stemR(), 0.0)) * var0.lowDust();
   }

   public static double churnRate(MushroomModel.Shape var0, double var1) {
      double var3 = Math.sqrt(0.5 * (var0.ringA() * var0.ringA() + var0.ringB() * var0.ringB()));
      return var1 / Math.max(var3, 1.0);
   }

   public static MushroomModel.Churn churn(double var0, double var2, boolean var4) {
      double var5 = 3.0 * CloudModel.stabilizationSeconds(var0);
      double var7 = Math.max(0.0, var2);
      double[] var9 = new double[257];
      double var10 = 0.0;
      double var12 = 0.0;

      for (int var14 = 1; var14 <= 256; var14++) {
         double var15 = var5 * var14 * var14 / 65536.0;
         MushroomModel.Shape var17 = shape(var15, var0, var7, var4, 0.0, (StemDust)null);
         double var18 = var17 == null ? 0.0 : churnRate(var17, CloudModel.riseSpeed(var15, var7, var0, var4));
         if (var14 == 1) {
            var10 = var18;
         }

         var9[var14] = var9[var14 - 1] + 0.5 * (var10 + var18) * (var15 - var12);
         var10 = var18;
         var12 = var15;
      }

      return new MushroomModel.Churn(var5, var9);
   }

   public static double stemRadius(double var0, double var2, double var4) {
      double var6 = clamp(var0, 0.0, 1.0);
      double var8 = Math.pow(1.0 - var6, 6.0);
      return var2 * (0.85 + 0.45 * var6 * var6) + var4 * var8;
   }

   public static double stemRise(double var0, double var2, double var4, boolean var6) {
      return 0.3 * (CloudModel.top(var0, var2, var4, var6) - CloudModel.top(0.0, var2, var4, var6));
   }

   public static double driftShare(double var0, double var2) {
      return clamp(var0 / Math.max(var2, 1.0), 0.0, 1.0);
   }

   private static double lerp(double var0, double var2, double var4) {
      return var0 + (var2 - var0) * var4;
   }

   static double smooth(double var0, double var2, double var4) {
      double var6 = clamp((var4 - var0) / (var2 - var0), 0.0, 1.0);
      return var6 * var6 * (3.0 - 2.0 * var6);
   }

   static double clamp(double var0, double var2, double var4) {
      return Math.max(var2, Math.min(var4, var0));
   }

   public static final class Churn {
      private final double end;
      private final double[] turns;

      Churn(double var1, double[] var3) {
         this.end = var1;
         this.turns = var3;
      }

      public double end() {
         return this.end;
      }

      public double at(double var1) {
         int var3 = this.turns.length - 1;
         if (var1 <= 0.0) {
            return 0.0;
         } else if (var1 >= this.end) {
            return this.turns[var3];
         } else {
            double var4 = var3 * Math.sqrt(var1 / this.end);
            int var6 = Math.min((int)var4, var3 - 1);
            double var7 = this.end * var6 * var6 / ((double)var3 * var3);
            double var9 = this.end * (var6 + 1) * (var6 + 1) / ((double)var3 * var3);
            return this.turns[var6] + (this.turns[var6 + 1] - this.turns[var6]) * (var1 - var7) / (var9 - var7);
         }
      }
   }

   public record Shape(
      double t,
      double life,
      double top,
      double capBottom,
      double capY,
      double capR,
      double ringR,
      double ringA,
      double ringB,
      double domeY,
      double domeR,
      double domeH,
      double capDrops,
      double capNo2,
      double stemTop,
      double stemR,
      double stemTau,
      double lowDust,
      double skirtR,
      double skirtW,
      double skirtH,
      double skirtTau,
      double endTop
   ) {
   }
}
