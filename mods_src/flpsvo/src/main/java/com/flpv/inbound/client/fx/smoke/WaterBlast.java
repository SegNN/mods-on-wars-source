package com.flpv.inbound.client.fx.smoke;

import com.flpv.inbound.nuclear.model.WaterModel;
import net.minecraft.util.Mth;

public final class WaterBlast {
   static final double[] DEPTH = new double[]{0.0, 0.5, 1.0, 1.5, 2.0, 2.5, 3.0, 3.5, 4.0, 4.5, 5.0, 5.5, 6.0, 6.5, 7.0, 7.5, 8.0, 8.5, 9.0};
   static final double[] SCALED_R = new double[]{8.3, 8.3, 8.3, 10.0, 12.8, 12.8, 12.8, 12.8, 12.8, 11.6, 10.6, 9.5, 8.5, 7.4, 6.4, 5.4, 4.3, 3.3, 2.3};
   static final double[] SCALED_H = new double[]{29.7, 38.6, 38.6, 29.0, 20.6, 19.7, 18.9, 18.0, 17.1, 16.2, 15.4, 13.6, 9.5, 5.9, 5.9, 5.9, 5.9, 5.9, 5.9};
   static final double MARGIN_H = 1.4;
   static final double MARGIN_R = 1.3;
   static final double BAKER_KG = 2.3E7;
   static final double BAKER_WATER_KG = 1.0E9;
   static final double BAKER_TOP = 1800.0;
   static final double DROP_R = 5.0E-4;
   static final double MIST = 0.02;
   static final double MIST_DROP_R = 5.0E-5;
   static final double AIR_MU = 1.81E-5;
   static final double DRAG_WATER = 0.0012;
   static final double KARMAN = 0.4;
   static final double ROUSE_SUSPENDED = 2.5;
   static final double G = 9.80665;
   static final double SPEED_MIN = 0.35;
   static final double[] TILTS = new double[]{0.0, 0.5, 1.0};
   static final int[] AROUND = new int[]{1, 5, 7};
   static final double JET_HALO = 0.5;
   static final double FOAM_S = 15.0;
   static final int RING = 8;
   public final double height;
   public final double radius;
   public final double rise;
   public final double water;
   public final double depth;
   public final double waterDepth;
   public final double speed;
   public final double cone;
   public final double jet;
   public final double halo;
   private final CloudModel.Air air;
   private final double kg;
   private double mistLife = -1.0;
   private double mistEdge0 = -1.0;

   public WaterBlast(double var1, double var3, double var5, CloudModel.Air var7) {
      this.air = var7;
      this.kg = var1;
      this.depth = Math.max(0.0, var3);
      this.waterDepth = var5 > 0.0 ? var5 : Double.POSITIVE_INFINITY;
      double var8 = Math.cbrt(Math.max(var1, 0.0));
      double var10 = var1 > 0.0 ? this.depth / Math.pow(var1, 0.25) : 0.0;
      this.height = table(SCALED_H, var10) * var8 / 1.4;
      this.radius = table(SCALED_R, var10) * var8 / 1.3;
      this.water = this.height > 0.0 ? 1.0E9 * var1 / 2.3E7 * 1800.0 / this.height : 0.0;
      double var12 = 0.0;
      double var14 = 1.0;
      double var16 = this.height;
      double var18 = 0.0;
      double var20 = 1.0;
      if (this.height > 0.0) {
         double var22 = this.water * 3.0 / 1.0 / directions();
         var12 = 0.5 * this.radius / 3.0;

         for (int var24 = 0; var24 < 30; var24++) {
            var16 = Math.max(0.5 * this.height, this.height - var14 * var12);
            var14 = visible(var22 / (1.3 * var16) / (Math.sqrt(Math.PI * 2) * var12));
            var12 = 0.5 * this.radius / var14;
         }

         var16 = Math.max(0.5 * this.height, this.height - var14 * var12);

         for (int var29 = 0; var29 < 30; var29++) {
            double var25 = Math.cos(var18);
            var20 = visible(var22 / (1.3 * var16 * 2.0 * var25) / (Math.sqrt(Math.PI * 2) * var12));
            var18 = 0.5 * Math.asin(Mth.clamp((this.radius - var20 * var12 / var25) / (2.0 * var16), 0.0, 1.0));
         }
      }

      this.jet = var12;
      this.halo = var14;
      this.speed = Math.sqrt(19.6133 * var16);
      this.rise = this.speed / 9.80665;
      this.cone = var18;
   }

   static double visible(double var0) {
      return Math.sqrt(2.0 * Math.log(Math.max(var0, 0.054365636569180906) / 0.02));
   }

   static double table(double[] var0, double var1) {
      if (var1 <= DEPTH[0]) {
         return var0[0];
      } else {
         for (int var3 = 1; var3 < DEPTH.length; var3++) {
            if (var1 <= DEPTH[var3]) {
               double var4 = (var1 - DEPTH[var3 - 1]) / (DEPTH[var3] - DEPTH[var3 - 1]);
               return var0[var3 - 1] + var4 * (var0[var3] - var0[var3 - 1]);
            }
         }

         return var0[var0.length - 1];
      }
   }

   double flight(double var1, double var3) {
      return 2.0 * var1 * this.speed * Math.cos(var3) / 9.80665;
   }

   public double top(double var1) {
      return !(var1 <= 0.0) && !(var1 >= 2.0 * this.rise) ? this.speed * var1 - 4.903325 * var1 * var1 : 0.0;
   }

   double slowest(double var1, double var3) {
      return Math.max(0.35, 9.80665 * Math.max(var1, 0.0) / (2.0 * Math.max(this.speed, 1.0E-9) * Math.cos(var3)));
   }

   double share(double var1, double var3) {
      return Mth.clamp((1.0 - this.slowest(var1, var3)) / 0.65, 0.0, 1.0);
   }

   public double aloft(double var1) {
      if (var1 <= 0.0) {
         return 1.0;
      } else {
         double var3 = 0.0;
         double var5 = 0.0;

         for (int var7 = 0; var7 < TILTS.length; var7++) {
            var5 += AROUND[var7];
            var3 += AROUND[var7] * this.share(var1, TILTS[var7] * this.cone);
         }

         return var3 / var5;
      }
   }

   public double fallen(double var1) {
      double var3 = 0.0;

      for (double var8 : TILTS) {
         double var10 = var8 * this.cone;
         double var12 = Math.min(1.0, 9.80665 * Math.max(var1, 0.0) / (2.0 * Math.max(this.speed, 1.0E-9) * Math.cos(var10)));
         if (var12 >= 0.35) {
            var3 = Math.max(var3, var12 * var12 * this.speed * this.speed * Math.sin(2.0 * var10) / 9.80665);
         }
      }

      return var3;
   }

   static double asGridDrops(double var0) {
      return asGridDrops(var0, 5.0E-4);
   }

   static double asGridDrops(double var0, double var2) {
      return var0 * 3.0 / (2000.0 * var2) / 600.0;
   }

   static double mistSettling() {
      return 0.30100214855739715;
   }

   double mistLeft(double var1) {
      if (var1 <= 0.0) {
         return 1.0;
      } else {
         byte var3 = 24;
         double var4 = 0.0;
         double var6 = mistSettling();
         double var8 = Math.sqrt(17.079468445347132);

         for (int var10 = 0; var10 < var3; var10++) {
            double var11 = var1 * (var10 + 0.5) / var3;
            var4 += var6 / (var8 * this.mistSigmaV(var11)) * var1 / var3;
         }

         return Math.exp(-var4);
      }
   }

   double landing() {
      return this.flight(0.35, this.cone);
   }

   public double surgeRadius(double var1) {
      if (var1 <= 0.0) {
         return 0.0;
      } else {
         double var3 = this.surgeReach();
         double var5 = var3 / Math.max(this.speed, 1.0E-9);
         return this.radius + var3 * (1.0 - Math.exp(-var1 / Math.max(var5, 0.001)));
      }
   }

   double surgeReach() {
      return WaterModel.surgeReach(this.kg / 1000000.0);
   }

   double surgeTop() {
      return Math.max(1.0, WaterModel.surgeTop(this.kg / 1000000.0));
   }

   public double mistLife() {
      if (this.mistLife >= 0.0) {
         return this.mistLife;
      } else {
         double var1 = 0.0;
         double var3 = 3600.0;

         for (int var5 = 0; var5 < 30; var5++) {
            double var6 = 0.5 * (var1 + var3);
            if (this.mistTau(var6) >= 0.02) {
               var1 = var6;
            } else {
               var3 = var6;
            }
         }

         this.mistLife = Math.max(this.landing() + var1, 2.0 * this.rise);
         return this.mistLife;
      }
   }

   double mistTau(double var1) {
      double var3 = 600.0 * asGridDrops(0.02 * this.water, 5.0E-5) / 8.0 * this.mistLeft(var1);
      double var5 = this.mistSigmaV(var1);
      return var3 / ((Math.PI * 2) * this.mistSigmaH(var1, this.ringCentre(var1, var3, var5)) * var5);
   }

   double ringCentre(double var1, double var3, double var5) {
      double var7 = this.surgeRadius(var1);
      double var9 = 0.5 * var7;

      for (int var11 = 0; var11 < 8; var11++) {
         double var12 = this.mistSigmaH(var1, var9);
         var9 = Math.max(0.0, var7 - visible(var3 / ((Math.PI * 2) * var12 * var5)) * var12);
      }

      return var9;
   }

   double mistSigmaH(double var1, double var3) {
      double var5 = CloudModel.spreadH(this.air.spread(), this.path(var1));
      double var7 = Math.PI * Math.max(var3, this.radius / 2.0) / 8.0;
      return Math.sqrt(var7 * var7 + var5 * var5);
   }

   double mistSigmaV(double var1) {
      double var3 = this.suspended() * CloudModel.spreadV(this.air.spread(), this.path(var1));
      double var5 = this.surgeTop() / (1.0 + this.mistEdge0());
      return Math.sqrt(var5 * var5 + var3 * var3);
   }

   double suspended() {
      double var1 = Math.sqrt(0.0012) * Math.hypot(this.air.windX(), this.air.windZ());
      return var1 <= 0.0 ? 0.0 : Mth.clamp(1.0 - mistSettling() / (0.4 * var1) / 2.5, 0.0, 1.0);
   }

   private double mistEdge0() {
      if (this.mistEdge0 < 0.0) {
         double var1 = 600.0 * asGridDrops(0.02 * this.water, 5.0E-5) / 8.0;
         double var3 = Math.PI * Math.max(this.radius, 0.001) / 8.0;
         double var5 = this.surgeTop() / 4.0;

         for (int var7 = 0; var7 < 8; var7++) {
            var5 = this.surgeTop() / (1.0 + visible(var1 / ((Math.PI * 2) * var3 * var5)));
         }

         this.mistEdge0 = this.surgeTop() / var5 - 1.0;
      }

      return this.mistEdge0;
   }

   private double path(double var1) {
      return Math.max(1.0, Math.hypot(this.air.windX(), this.air.windZ()) * this.air.wind(this.surgeTop())) * Math.max(0.0, var1);
   }

   public void bounds(double var1, SmokeBounds var3, double var4, double var6, double var8) {
      if (!(var1 < 0.0)) {
         if (var1 < 2.0 * this.speed / 9.80665) {
            double var10 = this.speed * var1 + 10.0 * this.jet;
            var3.box(var4 - var10, var6 - 10.0 * this.jet, var8 - var10, var4 + var10, var6 + var10, var8 + var10);
         }

         double var24 = var1 - this.landing();
         if (var24 > 0.0 && var1 <= this.mistLife()) {
            double var12 = this.surgeRadius(var24);
            double var14 = this.mistSigmaV(var24);
            double var16 = 10.0 * Math.max(this.mistSigmaH(var24, var12), var14);
            double var18 = this.air.wind(this.surgeTop()) * var24;
            double var20 = var4 + this.air.windX() * var18;
            double var22 = var8 + this.air.windZ() * var18;
            var3.box(var20 - var12 - var16, var6 + var14 - var16, var22 - var12 - var16, var20 + var12 + var16, var6 + var14 + var16, var22 + var12 + var16);
         }
      }
   }

   public boolean blobs(double var1, SmokeGrid.Sink var3, double var4, double var6, double var8) {
      if (var1 < 0.0) {
         return true;
      } else {
         double var10 = asGridDrops(this.water) / directions();
         double var12 = 4.903325 * var1 * var1;

         for (int var14 = 0; var14 < TILTS.length; var14++) {
            double var15 = TILTS[var14] * this.cone;
            double var17 = this.slowest(var1, var15);
            if (!(var17 >= 1.0)) {
               double var19 = (1.0 - var17) / 0.65;
               double var21 = Math.cos(var15);
               double var23 = Math.sin(var15);
               double var25 = 0.5 * (1.0 + var17) * this.speed * var1;
               double var27 = 0.5 * (1.0 - var17) * this.speed * var1;
               double var29 = Math.max(0.0, 0.5 * (1.0 + var17) * this.speed * var21 - 9.80665 * var1);

               for (int var31 = 0; var31 < AROUND[var14]; var31++) {
                  double var32 = (Math.PI * 2) * (var31 + 0.5 * var14) / AROUND[var14];
                  double var34 = var23 * Math.cos(var32);
                  double var36 = var23 * Math.sin(var32);
                  var3.segment(
                     var4 + var25 * var34,
                     var6 + var25 * var21 - var12,
                     var8 + var25 * var36,
                     var27 * var34,
                     var27 * var21,
                     var27 * var36,
                     this.jet,
                     this.jet,
                     0.0,
                     0.0,
                     var10 * var19,
                     1.0F,
                     1.0F,
                     1.0F,
                     288.15,
                     var29
                  );
               }
            }
         }

         double var38 = var1 - this.landing();
         if (var38 > 0.0) {
            if (var1 > this.mistLife()) {
               return false;
            }

            double var16 = asGridDrops(0.02 * this.water, 5.0E-5) * (1.0 - this.aloft(var1)) * this.mistLeft(var38) / 8.0;
            double var18 = this.mistSigmaV(var38);
            double var20 = this.air.wind(this.surgeTop()) * var38;
            double var22 = this.ringCentre(var38, 600.0 * var16, var18);
            double var24 = this.mistSigmaH(var38, var22);
            if (var16 > 0.0) {
               for (int var26 = 0; var26 < 8; var26++) {
                  double var39 = (Math.PI * 2) * var26 / 8.0;
                  var3.blob(
                     var4 + var22 * Math.cos(var39) + this.air.windX() * var20,
                     var6 + var18,
                     var8 + var22 * Math.sin(var39) + this.air.windZ() * var20,
                     var24,
                     var18,
                     0.0,
                     0.0,
                     var16,
                     1.0F,
                     1.0F,
                     1.0F,
                     288.15,
                     0.0
                  );
               }
            }
         }

         return true;
      }
   }

   static int directions() {
      int var0 = 0;

      for (int var4 : AROUND) {
         var0 += var4;
      }

      return var0;
   }

   public double waveRadius(double var1) {
      return this.radius / 2.0 + this.waveSpeed() * Math.max(0.0, var1);
   }

   public double waveSpeed() {
      if (this.radius <= 0.0) {
         return 0.0;
      } else {
         double var1 = Math.PI / this.radius;
         double var3 = var1 * this.waterDepth;
         if (var3 > 20.0) {
            return 0.5 * Math.sqrt(9.80665 / var1);
         } else {
            return var3 < 1.0E-6
               ? Math.sqrt(9.80665 * this.waterDepth)
               : 0.5 * Math.sqrt(9.80665 * Math.tanh(var3) / var1) * (1.0 + 2.0 * var3 / Math.sinh(2.0 * var3));
         }
      }
   }

   public double waveLength() {
      return 2.0 * this.radius;
   }

   public double waveAt(double var1, double var3) {
      double var5 = this.radius / 2.0;
      return Math.sqrt(var5 / Math.max(var1, var5)) * Math.exp(-var3 / 60.0);
   }

   public double foam(double var1, double var3) {
      double var5 = 1.0;
      double var7;
      if (var1 <= this.radius / 2.0) {
         var7 = var3;
      } else {
         double var9 = this.speed * this.speed * Math.sin(2.0 * this.cone) / 9.80665;
         if (var1 > var9) {
            double var11 = (var1 - var9) / Math.max(this.jet, 1.0E-9);
            if (var11 > this.halo) {
               return 0.0;
            }

            var5 = Math.exp(-0.5 * var11 * var11);
         }

         double var13 = Math.sqrt(Math.min(var1, var9) / Math.max(var9, 1.0E-9));
         var7 = var3 - this.flight(Math.max(var13, 0.35), this.cone);
      }

      return var7 < 0.0 ? 0.0 : var5 * Math.exp(-var7 / 15.0);
   }

   public double waterLife() {
      return 2.0 * this.rise + 60.0;
   }
}
