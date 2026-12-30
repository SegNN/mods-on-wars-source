package com.flpv.inbound.client.fx.smoke;

import com.flpv.inbound.client.fx.plume.Motor;
import com.flpv.inbound.nuclear.model.DustModel;

public final class LaunchCloud implements SmokeGrid.Source {
   public static final double SPREAD = 0.094;
   static final double DECAY = 5.0;
   public static final double DUST_PER_KG = 1.0;
   static final double JET_DECAY = 5.8;
   private final CloudModel.Air air;
   private final double groundY;
   private final double visualScale;
   private final float dustR;
   private final float dustG;
   private final float dustB;
   private final double loose;
   private final double born;
   private double heat;
   private double soot;
   private double water;
   private double dust;
   private double sumX;
   private double sumZ;
   private double sumT;
   private double sumR;
   private double padX;
   private double padZ;
   private double impulse;
   private double pushX;
   private double pushDown;
   private double pushZ;
   private double pushMoment;
   private double aheadX = 1.0;
   private double aheadZ;
   private double[] fanAzimuth = new double[0];
   private double[] fanShare = new double[0];
   private Thermal thermal;
   private double life;
   private final double[] matter = new double[2];
   private boolean gone;
   private double builtHeat;
   private double lastFeed;
   static final double REBUILD = 1.25;

   @Override
   public boolean volume() {
      return true;
   }

   public LaunchCloud(CloudModel.Air var1, double var2, double var4, float var6, float var7, float var8, double var9) {
      this(var1, var2, var4, var6, var7, var8, var9, 1.0);
   }

   public LaunchCloud(CloudModel.Air var1, double var2, double var4, float var6, float var7, float var8, double var9, double var11) {
      this.air = var1;
      this.groundY = var2;
      this.visualScale = Math.max(0.25, Math.min(1.0, var11));
      this.loose = Math.max(0.0, Math.min(1.0, var4));
      this.dustR = SmokeGrid.dustAlbedo(var6);
      this.dustG = SmokeGrid.dustAlbedo(var7);
      this.dustB = SmokeGrid.dustAlbedo(var8);
      this.born = var9;
   }

   public static double mortonLength(Motor var0) {
      double var1 = var0.exhaust() * var0.velocity() / 1.225;
      double var3 = Thermal.buoyancy(var0.heatFlow());
      return var3 <= 0.0 ? Double.POSITIVE_INFINITY : Math.pow(var1, 0.75) / Math.sqrt(var3);
   }

   public static double reach(double var0, double var2) {
      double var4 = -var2 + 0.094 * Math.sqrt(Math.max(0.0, 1.0 - var2 * var2));
      return var4 <= 1.0E-6 ? Double.POSITIVE_INFINITY : Math.max(0.0, var0) / var4;
   }

   public static boolean impinges(Motor var0, double var1, double var3) {
      return reach(var1, var3) <= mortonLength(var0);
   }

   public boolean feed(Motor var1, double var2, double var4, double var6, double var8, double var10, double var12, double var14) {
      return this.feed(var1, var2, SmokeGrid.seconds(0.0F), var4, var6, var8, var10, var12, var14);
   }

   public boolean feed(Motor var1, double var2, double var4, double var6, double var8, double var10, double var12, double var14, double var16) {
      double var18 = reach(var8 - this.groundY, var14);
      if (var18 <= mortonLength(var1) && !(var2 <= 0.0)) {
         double var20 = var1.heatFlow() * var2;
         if (this.heat == 0.0) {
            this.padX = var6 + var12 * var18;
            this.padZ = var10 + var16 * var18;
         }

         if (var1.smoke() != null) {
            Matter.of(var1.smoke(), var1.smokeFlow() * var2, this.matter);
            this.soot = this.soot + this.matter[0];
            this.water = this.water + this.matter[1];
         }

         this.dust = this.dust + 1.0 * this.loose * var1.exhaust() * var2;
         double var22 = diameter(var1);
         double var24 = var1.exitTemperature() - 288.15;
         double var26 = Math.max(1.0, var24 * Math.min(1.0, 5.0 * var22 / Math.max(var18, 1.0E-6)));
         this.heat += var20;
         double var28 = var1.exhaust() * var1.velocity() * var2;
         this.impulse += var28;
         this.pushMoment = this.pushMoment + var28 * Math.max(0.0, var4 - this.born);
         this.pushX += var28 * var12;
         this.pushDown -= var28 * var14;
         this.pushZ += var28 * var16;
         this.sumX += var20 * (var6 + var12 * var18);
         this.sumZ += var20 * (var10 + var16 * var18);
         this.sumT += var20 * var26;
         this.sumR = this.sumR + var20 * (0.094 * var18 + var1.exitRadius());
         this.lastFeed = SmokeGrid.seconds(0.0F);
         if (this.thermal == null || this.heat >= 1.25 * this.builtHeat) {
            this.build();
         }

         return true;
      } else {
         return false;
      }
   }

   static double diameter(Motor var0) {
      return 2.0 * var0.exitRadius() * Math.sqrt(var0.nozzles() * var0.exitDensity() / 1.225);
   }

   public static double column(Motor var0, double var1, double var3) {
      double var5 = var0.velocity() * Math.min(1.0, 5.8 * diameter(var0) / Math.max(var1, 1.0E-6));
      return Math.min(1.0, 1.0 / Math.max(var5 * var3, 1.0E-12));
   }

   private void build() {
      double var1 = 288.15 + this.sumT / this.heat;
      this.thermal = new Thermal(Thermal.buoyancy(this.heat), 9.80665 * (1.0 - 288.15 / var1), Math.max(0.5, this.sumR / this.heat), this.air);
      this.builtHeat = this.heat;
      this.life = this.lifeSeconds();
      this.fan();
   }

   private void fan() {
      double var1 = Math.hypot(this.pushX, this.pushZ);
      double var3 = Math.hypot(var1, this.pushDown);
      if (!(this.impulse <= 0.0) && !(var3 <= 0.0)) {
         if (var1 > 1.0E-9 * var3) {
            this.aheadX = this.pushX / var1;
            this.aheadZ = this.pushZ / var1;
         }

         double var5 = Math.max(0.0, this.pushDown) / var3;
         this.fanAzimuth = WallJet.azimuths(var5, 32);
         this.fanShare = new double[this.fanAzimuth.length];

         for (int var7 = 0; var7 < this.fanAzimuth.length; var7++) {
            this.fanShare[var7] = WallJet.share(var5, this.fanAzimuth[var7]);
         }
      } else {
         this.fanAzimuth = new double[0];
         this.fanShare = new double[0];
      }
   }

   double[] fanMoments(double var1, double var3, double var5) {
      int var7 = this.fanAzimuth.length;
      double[] var8 = new double[5];
      if (var7 == 0) {
         var8[2] = var8[3] = 0.6 * var3 * var3;
         var8[4] = 0.75 * var3;
         return var8;
      } else {
         double var9 = 0.0;
         double var11 = 0.0;
         double var13 = 0.0;
         double var15 = 0.0;
         double var17 = 0.0;
         double var19 = Math.max(0.0, this.impulse * var1 - this.pushMoment);

         for (int var21 = 0; var21 < var7; var21++) {
            double var22 = this.fanShare[var21];
            double var24 = WallJet.reach(this.impulse * var22, var19 * var22, var3, var5);
            double var26 = Math.cos(this.fanAzimuth[var21]);
            double var28 = Math.sin(this.fanAzimuth[var21]);
            var9 += 0.75 * var24 * var26;
            var11 += 0.75 * var24 * var28;
            var13 += 0.6 * var24 * var24 * var26 * var26;
            var15 += 0.6 * var24 * var24 * var28 * var28;
            var17 += 0.75 * var24;
         }

         var9 /= var7;
         var11 /= var7;
         var8[0] = var9;
         var8[1] = var11;
         var8[2] = Math.max(0.0, var13 / var7 - var9 * var9);
         var8[3] = Math.max(0.0, var15 / var7 - var11 * var11);
         var8[4] = var17 / var7;
         return var8;
      }
   }

   @Override
   public boolean budgeted() {
      return true;
   }

   @Override
   public double age(double var1) {
      return Math.max(0.0, var1 - this.born);
   }

   @Override
   public long seed() {
      return Double.doubleToLongBits(this.born) * 31L + Double.doubleToLongBits(this.groundY);
   }

   @Override
   public double puffGrowth(double var1) {
      if (this.thermal == null) {
         return 1.0;
      } else {
         double var3 = Math.max(0.0, var1 - this.born);
         return this.thermal.sigmaH(var3) / Math.max(this.thermal.sigmaH(0.0), 1.0E-6);
      }
   }

   public boolean fed() {
      return this.thermal != null;
   }

   public Thermal thermal() {
      return this.thermal;
   }

   public double heat() {
      return this.heat;
   }

   public double soot() {
      return this.soot;
   }

   public double water() {
      return this.water;
   }

   public double dust() {
      return this.dust;
   }

   public double life() {
      return this.life;
   }

   double tau(double var1) {
      double var3 = 10000.0 * this.soot + 600.0 * this.water + DustModel.K_MIX * 0.5 * this.dust * DustModel.aloft(var1, this.thermal.height(var1));
      return var3 / ((Math.PI * 2) * this.thermal.sigmaH(var1) * this.thermal.sigmaV(var1));
   }

   private double lifeSeconds() {
      double var1 = 0.0;
      double var3 = 3600.0;
      if (this.tau(var3) >= 0.02) {
         return var3;
      } else {
         for (int var5 = 0; var5 < 40; var5++) {
            double var6 = 0.5 * (var1 + var3);
            if (this.tau(var6) >= 0.02) {
               var1 = var6;
            } else {
               var3 = var6;
            }
         }

         return var1;
      }
   }

   @Override
   public boolean ended() {
      return this.gone || this.thermal != null && SmokeGrid.seconds(0.0F) - this.born >= this.life;
   }

   double settleFrom() {
      return !this.gone && this.thermal != null && this.heat > this.builtHeat ? this.lastFeed + 0.1 : Double.POSITIVE_INFINITY;
   }

   public static LaunchCloud settle(Iterable<LaunchCloud> var0, double var1) {
      LaunchCloud var3 = null;

      for (LaunchCloud var5 : var0) {
         if (var5.settleFrom() < var1 && (var3 == null || var5.settleFrom() < var3.settleFrom())) {
            var3 = var5;
         }
      }

      if (var3 != null) {
         var3.build();
      }

      return var3;
   }

   public void end() {
      this.gone = true;
   }

   @Override
   public boolean emit(double var1, SmokeGrid.Sink var3) {
      double var4 = this.visualScale;
      SmokeGrid.Sink var6 = var4 == 1.0
         ? var3
         : (var4x, var6x, var8, var10, var12, var14, var16, var18, var20, var22, var24, var26, var27x, var28, var29x, var31) -> var3.segment(
            this.padX + (var4x - this.padX) * var4,
            this.groundY + (var6x - this.groundY) * var4,
            this.padZ + (var8 - this.padZ) * var4,
            var10 * var4,
            var12 * var4,
            var14 * var4,
            var16 * var4,
            var18 * var4,
            var20 * var4 * var4 * var4,
            var22 * var4 * var4 * var4,
            var24 * var4 * var4 * var4,
            var26,
            var27x,
            var28,
            var29x,
            var31
         );
      if (this.gone) {
         return false;
      } else if (this.thermal == null) {
         return true;
      } else {
         double var7 = Math.max(0.0, var1 - this.born);
         if (var7 >= this.life) {
            return false;
         } else {
            double var9 = this.life < 3600.0 ? 1.0 : Math.min(1.0, (this.life - var7) / (0.1 * this.life));
            double var11 = this.padX;
            double var13 = this.padZ;
            double var15 = var11 + Math.max(-7.0, Math.min(7.0, this.thermal.driftX(var7) * 0.25));
            double var17 = var13 + Math.max(-7.0, Math.min(7.0, this.thermal.driftZ(var7) * 0.25));
            double var19 = this.groundY + Math.min(this.thermal.height(var7), 8.0) * Math.exp(-var7 / 20.0);
            double var21 = 0.5 * this.dust * DustModel.aloft(var7, this.thermal.height(var7)) * var9;
            var6.blob(
               var15,
               var19,
               var17,
               Math.min(12.0, this.thermal.sigmaH(var7)),
               Math.min(5.0, this.thermal.sigmaV(var7)),
               this.soot * var9 * 0.22,
               var21 * 0.35,
               this.water * var9 * 0.4,
               0.7F,
               0.72F,
               0.73F,
               this.thermal.kelvin(var7),
               this.thermal.rise(var7)
            );
            double var23 = Math.min(11.0, 2.0 + 0.65 * Math.sqrt(Math.max(0.0, this.sumR / this.heat))) * (1.0 - 0.75 * Math.exp(-var7 / 2.4));
            double var25 = Math.exp(-var7 / 8.0);
            double var27 = Math.min(32.0, (0.22 * this.dust + 0.04 * this.soot + 0.035 * this.water) * var25 * var9);

            for (int var29 = 0; var29 < 8; var29++) {
               double var30 = var29 * Math.PI / 4.0 + (this.seed() & 31L) * 0.19;
               double var32 = var23 * (0.72 + 0.27 * Math.sin(var29 * 31.7));
               double var34 = 0.28 + (0.65 + 0.11 * var29) * (1.0 - Math.exp(-var7 * 3.0)) * var25;
               var6.blob(
                  var11 + Math.cos(var30) * var32,
                  this.groundY + var34,
                  var13 + Math.sin(var30) * var32,
                  0.85 + var23 * 0.21,
                  0.6 + var34 * 0.36,
                  0.0,
                  var27 / 8.0,
                  0.0,
                  Math.max(0.66F, this.dustR),
                  Math.max(0.68F, this.dustG),
                  Math.max(0.7F, this.dustB),
                  288.15,
                  0.0
               );
            }

            return true;
         }
      }
   }
}
