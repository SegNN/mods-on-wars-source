package com.flpv.inbound.nuclear.model;

public final class DustModel {
   static final double[] SIZE_UM = new double[]{3.0, 15.0, 40.0, 120.0, 400.0};
   public static final double PM10_SHARE = 0.2;
   static final double[] SHARE = new double[]{0.2, 0.3, 0.3, 0.15, 0.05};
   static final double[] SETTLE = new double[]{7.3E-4, 0.018, 0.118, 0.745, 3.03};
   static final double EXTINCTION_Q = 2.0;
   static final double GRAIN_DENSITY = 2650.0;
   static final double[] K = new double[SIZE_UM.length];
   public static final double K_MIX;
   static final double ROUGHNESS = 0.05;
   static final double SUSPEND = 10.0;
   static final double AIR_DENSITY = 1.2;
   private static final int LIFT_STEPS = 200;
   static final double DEBRIS_FROM_PSI = 0.6;
   static final double DEBRIS_FULL_PSI = 6.0;
   public static final double TOP_C = 0.1;
   static final double ENTRAIN = 0.2;
   static final double HEAT_SHARE = 0.2;
   static final double LAPSE = 0.005;
   static final double RHO_CP = 1206.0;
   public static final double RISE_S = 60.0;
   static final double TOP_MAX = 400.0;
   static final double FINE_S = 800.0;
   public static final double STEM_M = 1000.0;
   public static final double STEM_FROM_S = 10.0;
   public static final double STEM_S = 90.0;
   private static final double CAL_PER_CM2 = 41840.0;
   public static final double SALTATION_S = 0.25;

   public static double aloft(double var0, double var2) {
      return airborne(Math.max(var0, 0.0) / Math.max(var2, 1.0));
   }

   public static double airborne(double var0) {
      double var2 = 0.0;

      for (int var4 = 0; var4 < SHARE.length; var4++) {
         var2 += SHARE[var4] * Math.exp(-SETTLE[var4] * Math.max(var0, 0.0));
      }

      return var2;
   }

   public static double extinctionAloft(double var0) {
      double var2 = 0.0;

      for (int var4 = 0; var4 < SHARE.length; var4++) {
         var2 += K[var4] * SHARE[var4] * Math.exp(-SETTLE[var4] * Math.max(var0, 0.0));
      }

      return var2 / K_MIX;
   }

   private DustModel() {
   }

   static double smooth(double var0, double var2, double var4) {
      double var6 = Math.max(0.0, Math.min(1.0, (var4 - var0) / (var2 - var0)));
      return var6 * var6 * (3.0 - 2.0 * var6);
   }

   public static double destroyed(double var0) {
      return var0 <= 0.6 ? 0.0 : smooth(0.0, 1.0, Math.log(var0 / 0.6) / Math.log(10.0));
   }

   static double plate(double var0) {
      return 2.87 + 1.58 * Math.log10(Math.max(var0, 0.06) / 0.05);
   }

   static double friction(double var0, double var2) {
      return var0 / Math.sqrt(2.0) * Math.pow(plate(var2), -1.25);
   }

   private static double suspended(double var0, double var2, double var4, double var6) {
      return 1.8 * var0 * Math.pow(var2, 1.24) / (Math.pow(var6, 0.24) * Math.pow(var4, 2.8));
   }

   public static double flux(double var0, double var2, double var4, double var6) {
      double var8 = plate(var4);
      double var10 = friction(var2, var4);
      if (var10 <= var6) {
         return 0.0;
      } else if (var10 >= 10.0 * var6) {
         return suspended(var0, var2, var8, var6);
      } else {
         double var12 = 10.0 * var6;
         double var14 = var12 * Math.sqrt(2.0) * Math.pow(var8, 1.25);
         double var16 = suspended(var0, var14, var8, var6) / (var12 * var12 * var12 * 0.99);
         return var16 * var10 * var10 * var10 * (1.0 - var6 * var6 / (var10 * var10));
      }
   }

   static double shockedAir(double var0) {
      double var2 = 1.0 + Math.max(0.0, var0) / 101.325;
      return 1.2 * (6.0 * var2 + 1.0) / (var2 + 6.0);
   }

   static double soil(double var0, double var2, double var4, double var6) {
      return soil(var0, var2, var4, var6, 0.0);
   }

   static double soil(double var0, double var2, double var4, double var6, double var8) {
      double var10 = BlastModel.windSpeed(var0) * Math.sqrt(Math.max(0.0, var2));
      double var12 = BlastModel.frontSpeed(var0);
      double var14 = shockedAir(var0);
      double var16 = 10.0 * var6;
      double var18 = Math.pow(var6, 0.24);
      double var20 = 1.8 * var14 * Math.pow(var16 * Math.sqrt(2.0), 1.24) / (var18 * var16 * var16 * var16 * 0.99);
      double var22 = 0.0;
      double var24 = var4 / 200.0;

      for (int var26 = 0; var26 < 200; var26++) {
         double var27 = (var26 + 0.5) * var24;
         double var29 = var27 / var4;
         double var31 = var10 * (1.0 - var29) * Math.exp(-var29);
         double var33 = plate(var12 * var27);
         double var35 = Math.pow(var33, 1.25);
         double var37 = var31 / (Math.sqrt(2.0) * var35);
         if (var37 <= var6) {
            break;
         }

         double var39 = var37 >= var16
            ? 1.8 * var14 * Math.pow(var31, 1.24) / (var18 * Math.pow(var33, 2.8))
            : var20 * var37 * var37 * var37 * (1.0 - var6 * var6 / (var37 * var37)) / var35 * (var8 > 0.0 ? 1.0 - Math.exp(-var27 / var8) : 1.0);
         var22 += var39 * var24;
      }

      return var22;
   }

   public static double lifted(double var0) {
      double var2 = Math.max(0.0, Math.min(1.0, var0));
      double var4 = 1.0 - var2;
      return (0.25 - Math.exp(-2.0 * var2) * (var4 * var4 / 2.0 - var4 / 2.0 + 0.25)) / ((1.0 - Math.exp(-2.0)) / 4.0);
   }

   public static DustModel.Column column(double var0, double var2, double var4, boolean var6, double var7, DustModel.Surface var9) {
      double var10 = Math.max(0.0, var2);
      double var12 = Math.max(0.0, var0);
      double var14 = FireballModel.maxRadius(var4, var6);
      double var16 = Math.max(var10, var14);
      double var18 = Math.max(Math.hypot(var12, var16), var14);
      double var20 = ThermalModel.fluenceCalPerCm2(var18, var4, var6, var7) * 41840.0 * var16 / var18;
      return column(var12, var10, var4, var20, var14, var9);
   }

   public static DustModel.Column chemical(double var0, double var2, double var4, double var6) {
      return chemical(var0, var2, var4, var6, DustModel.Surface.FIELD);
   }

   public static DustModel.Column chemical(double var0, double var2, double var4, double var6, DustModel.Surface var8) {
      return column(Math.max(0.0, var0), Math.max(0.0, var2), var4, 0.0, var6, var8, 0.25);
   }

   private static DustModel.Column column(double var0, double var2, double var4, double var6, double var8, DustModel.Surface var10) {
      return column(var0, var2, var4, var6, var8, var10, 0.0);
   }

   private static DustModel.Column column(double var0, double var2, double var4, double var6, double var8, DustModel.Surface var10, double var11) {
      double var13 = BlastModel.kpa(HobBlast.psi(var0, var2, var4));
      double var15 = Math.cbrt(var4 / 15.0);
      double var17 = HobBlast.positivePhaseSeconds(var0, var2, var4);
      double var19 = HobBlast.alongGround(var0, var2, var4);
      double var21 = Math.min(var10.supply(), soil(var13, var19, var17, var10.threshold(), var11));
      double var23 = var10.debris() * destroyed(BlastModel.psi(var13));
      double var25 = waveTop(var0, var2, var4, var17);
      double var27 = Math.min(400.0 * var15, Math.sqrt(0.5599999999999999 * var6 / 6.03));
      return new DustModel.Column(var17, var21, var23, var25, var27, stemShare(var0, var4), stemFrom(var2, var4, var8), var0, var2, var4);
   }

   public static double stemShare(double var0, double var2) {
      double var4 = Math.cbrt(var2 / 15.0);
      return 1.0 - smooth(500.0 * var4, 1000.0 * var4, var0);
   }

   public static double stemFrom(double var0, double var2, double var4) {
      return 10.0 * Math.cbrt(var2 / 15.0) * smooth(var4, 2.0 * var4, Math.max(0.0, var0));
   }

   public static double waveTop(double var0, double var2, double var4, double var6) {
      double var8 = Math.max(1.0, Math.hypot(Math.max(0.0, var0), Math.max(0.0, var2)));
      return 0.1 * Math.pow(var8, 0.16666666666666666) * Math.pow(run(var0, var2, var4, var6), 0.8333333333333334);
   }

   static double run(double var0, double var2, double var4, double var6) {
      if (var6 <= 0.0) {
         return 0.0;
      } else {
         double var8 = Math.max(0.0, var0);
         return normalPath(var8, var8 + trace(var8, var2, var4, var6), var2, var4);
      }
   }

   static double normalPath(double var0, double var2, double var4, double var6) {
      double var8 = Math.max(0.0, var4);
      if (!(var8 <= 0.0) && !(var2 <= var0)) {
         double var10 = HobBlast.machStem(var8, var6);
         double var12 = 0.8 * var10;
         double var14 = 0.0;
         if (var0 < var12) {
            var14 += Math.hypot(Math.min(var2, var12), var8) - Math.hypot(var0, var8);
         }

         if (var2 > var10) {
            var14 += var2 - Math.max(var0, var10);
         }

         double var16 = Math.max(var0, var12);
         double var18 = Math.min(var2, var10);
         if (var18 > var16) {
            byte var20 = 8;
            double var21 = (var18 - var16) / var20;
            double var23 = Math.sqrt(HobBlast.alongGround(var16, var8, var6)) + Math.sqrt(HobBlast.alongGround(var18, var8, var6));

            for (int var25 = 1; var25 < var20; var25++) {
               var23 += (var25 % 2 == 1 ? 4 : 2) * Math.sqrt(HobBlast.alongGround(var16 + var25 * var21, var8, var6));
            }

            var14 += var23 * var21 / 3.0;
         }

         return var14;
      } else {
         return Math.max(0.0, var2 - var0);
      }
   }

   static double trace(double var0, double var2, double var4, double var6) {
      if (var6 <= 0.0) {
         return 0.0;
      } else {
         double var8 = Math.max(0.0, var0);
         double var10 = HobBlast.arrivalSeconds(var8, var2, var4) + var6;
         double var12 = 0.0;
         double var14 = -var6;
         double var16 = 343.0 * var6;

         double var18;
         for (var18 = HobBlast.arrivalSeconds(var8 + var16, var2, var4) - var10; var18 < 0.0; var18 = HobBlast.arrivalSeconds(var8 + var16, var2, var4) - var10) {
            var12 = var16;
            var14 = var18;
            var16 *= 2.0;
         }

         double var20 = var16;
         byte var22 = 0;

         for (int var23 = 0; var23 < 60 && var16 - var12 > 0.001 * var16; var23++) {
            var20 = var16 - var18 * (var16 - var12) / (var18 - var14);
            double var24 = HobBlast.arrivalSeconds(var8 + var20, var2, var4) - var10;
            if (var24 == 0.0) {
               return var20;
            }

            if (var24 > 0.0) {
               var16 = var20;
               var18 = var24;
               if (var22 < 0) {
                  var14 *= 0.5;
               }

               var22 = -1;
            } else {
               var12 = var20;
               var14 = var24;
               if (var22 > 0) {
                  var18 *= 0.5;
               }

               var22 = 1;
            }
         }

         return var20;
      }
   }

   public static double reach(double var0, double var2, boolean var4, double var5, DustModel.Surface var7, double var8) {
      double var10 = Math.max(0.0, var0);
      double var12 = HobBlast.rangeFor(0.1, var10, var2);
      return Solve.decreasingRoot(var8x -> column(var8x, var10, var2, var4, var5, var7).lifted(), var8, 1.0, Math.max(var12, 2.0), 1.0);
   }

   static {
      double var0 = 0.0;

      for (int var2 = 0; var2 < K.length; var2++) {
         K[var2] = 6.0 / (5300.0 * SIZE_UM[var2] * 1.0E-6);
         var0 += K[var2] * SHARE[var2];
      }

      K_MIX = var0;
   }

   public record Column(
      double positive, double soil, double debris, double first, double buoyant, double stem, double stemFrom, double ground, double hob, double yieldKt
   ) {
      public double mass() {
         return this.soil + this.debris;
      }

      public double ceiling() {
         double var1 = this.first();
         return Math.sqrt(var1 * var1 + this.buoyant * this.buoyant);
      }

      public double height(double var1) {
         if (var1 <= 0.0) {
            return 0.0;
         } else if (var1 <= this.positive) {
            return DustModel.waveTop(this.ground, this.hob, this.yieldKt, var1);
         } else {
            double var3 = this.first();
            double var5 = Math.min((var1 - this.positive) / 60.0, 1.0);
            return Math.sqrt(var3 * var3 + this.buoyant * this.buoyant * var5);
         }
      }

      double settled(double var1) {
         if (var1 <= this.positive) {
            return 0.0;
         } else {
            double var3 = this.first();
            double var5 = var1 - this.positive;
            double var7 = this.buoyant * this.buoyant / 60.0;
            if (var7 < 1.0E-9) {
               return var5 / var3;
            } else if (var5 <= 60.0) {
               return 2.0 * (Math.sqrt(var3 * var3 + var7 * var5) - var3) / var7;
            } else {
               double var9 = this.ceiling();
               return 2.0 * (var9 - var3) / var7 + (var5 - 60.0) / var9;
            }
         }
      }

      double left(double var1) {
         return Math.exp(-Math.max(var1 - this.positive, 0.0) / 800.0) * Math.exp(-this.stem * Math.max(var1 - this.stemFrom, 0.0) / 90.0);
      }

      double bin(int var1, double var2, double var4, double var6) {
         return DustModel.SHARE[var1] * this.mass() * DustModel.lifted(var2 / this.positive) * Math.exp(-DustModel.SETTLE[var1] * var4) * var6;
      }

      public double depth(double var1) {
         if (var1 <= 0.0) {
            return 0.0;
         } else {
            double var3 = this.settled(var1);
            double var5 = this.left(var1);
            double var7 = 0.0;

            for (int var9 = 0; var9 < DustModel.K.length; var9++) {
               var7 += DustModel.K[var9] * this.bin(var9, var1, var3, var5);
            }

            return var7;
         }
      }

      public double lifted() {
         return DustModel.K_MIX * this.mass();
      }

      public double fallout(double var1) {
         double var3 = this.height(var1);
         if (var3 <= 0.0) {
            return 0.0;
         } else {
            double var5 = this.settled(var1);
            double var7 = this.left(var1);
            double var9 = 0.0;

            for (int var11 = 0; var11 < DustModel.K.length; var11++) {
               var9 += DustModel.SETTLE[var11] * this.bin(var11, var1, var5, var7);
            }

            return var9 / var3;
         }
      }

      double airborne(int var1, double var2) {
         return Math.exp(-DustModel.SETTLE[var1] * this.settled(var2));
      }
   }

   public record Surface(double threshold, double supply, double debris) {
      public static final DustModel.Surface REFERENCE = new DustModel.Surface(0.34, 15.0, 0.1);
      public static final DustModel.Surface FIELD;
      public static final DustModel.Surface COVERED;
      public static final DustModel.Surface HARD;

      static {
         FIELD = new DustModel.Surface(REFERENCE.threshold, REFERENCE.supply, 0.0);
         COVERED = new DustModel.Surface(3.0, REFERENCE.supply, 0.0);
         HARD = new DustModel.Surface(REFERENCE.threshold, 6.0E-4, 0.0);
      }
   }
}
