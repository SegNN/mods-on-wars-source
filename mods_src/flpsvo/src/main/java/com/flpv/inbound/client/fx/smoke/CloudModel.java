package com.flpv.inbound.client.fx.smoke;

import com.flpv.inbound.client.fx.BlastSource;
import com.flpv.inbound.nuclear.model.BlackBody;
import com.flpv.inbound.nuclear.model.CraterModel;
import com.flpv.inbound.nuclear.model.DustModel;
import com.flpv.inbound.nuclear.model.FuelFireball;
import com.flpv.inbound.nuclear.model.FuelPool;
import com.flpv.inbound.util.LocalWind;
import com.flpv.inbound.util.Stability;
import com.flpv.inbound.warhead.BuriedBlast;
import com.flpv.inbound.warhead.GroundMaterial;
import java.util.Arrays;

public final class CloudModel {
   static final double G = 9.80665;
   static final double RHO = 1.225;
   static final double CP = 1005.0;
   static final double T_AIR = 288.15;
   public static final double T_AIR_K = 288.15;
   public static final double ALPHA = 0.285;
   public static final double N_STANDARD = Math.sqrt(1.1087523720111912E-4);
   public static final double HE_HEAT;
   public static final double RADIANT = 0.3;
   public static final double FUEL_BALL_K = Math.pow(4.849768286889013E12, 0.25);
   public static final double HE_BALL_HOT = 3000.0;
   public static final double HE_BALL_END = 1500.0;
   public static final double SOOT_K = 10000.0;
   public static final double SOOT_W = 0.25;
   public static final double SOOT_G = 0.5;
   public static final double DROP_K = 600.0;
   public static final double DROP_G = 0.85;
   public static final double SOOT_SURVIVES = 0.2;
   public static final double SOIL_DENSITY = 1600.0;
   public static final double DUST_LOFTED = 0.02;
   public static final double CLOUD_SHARE = 0.5;
   public static final double CRUSHED_HOT_SHARE = 0.5;
   public final GroundDust crushed;
   public static final double NUCLEAR_BLAST_SHARE = 0.5;
   public static final double CRATER_HOB = 0.1;
   public static final double SEEN = 0.02;
   public static final double DRAPER_K = 798.0;
   public static final double GLOW_FULL_K = 1200.0;
   public static final double POOL_SHARE = 0.25;
   public static final double LIFE_MAX = 3600.0;
   public final BlastSource source;
   public final CloudModel.Air air;
   public final BlastTarget target;
   public final double hob;
   static final int STEM_PIECES = 6;
   static final int LAYERS = 3;
   static final double SLICE = 0.85;
   private static final int[] LAYER_ORDER = new int[]{1, 0, 2};
   static final double[] LAYER_Q = new double[]{-Math.sqrt(0.8325000000000002), 0.0, Math.sqrt(0.8325000000000002)};
   static final double[] LAYER_W = new double[]{0.16666666666666666, 0.6666666666666666, 0.16666666666666666};
   public final GroundDust ground;
   public final double buoyancy;
   public final double soot;
   public final double dust;
   public final double fuelBall;
   public final double fuelBallSeconds;
   public final double heBall;
   public final double heBallSeconds;
   public final double burnSeconds;
   public final double fireSeconds;
   final FireballRadiation radiation;
   public final Thermal cooling;
   final double burnRadius;
   final double burnHeight;
   public final FuelPool pool;
   public final double poolKg;
   public final double poolRadius;
   public final double poolSeconds;
   public final double poolWatts;
   public final Thermal thermal;
   final double maxRise;
   public final double topZ;
   public final double topSeconds;
   public final double topR;
   public final double life;
   public static final double SMOKE_SEEN = 0.1;
   private static final double[] GLOW_LOG = new double[421];
   private static final double SHEAR_DT = 0.5;
   private double[] shearTable;
   private final double[] light = new double[4];
   private Condensation condensation;

   public CloudModel(BlastSource var1, CloudModel.Air var2) {
      this(var1, var2, false);
   }

   public CloudModel(BlastSource var1, CloudModel.Air var2, boolean var3) {
      this(var1, var2, var3, 0.0);
   }

   public CloudModel(BlastSource var1, CloudModel.Air var2, boolean var3, double var4) {
      this(var1, var2, var3, var4, GroundDust.Ground.BARE);
   }

   public CloudModel(BlastSource var1, CloudModel.Air var2, boolean var3, double var4, GroundDust.Ground var6) {
      this(var1, var2, BlastTarget.of(var3 ? GroundMaterial.WATER : GroundMaterial.DIRT, var1.chargeKg(), var4), var4, var6);
   }

   public CloudModel(BlastSource var1, CloudModel.Air var2, BlastTarget var3, double var4, GroundDust.Ground var6) {
      this(var1, var2, var3, var3.dust(var1.chargeKg()), 0.5, var4, var6);
   }

   public static boolean digs(double var0, double var2) {
      return var0 > 0.0 && var2 <= 0.17 * Math.cbrt(var0);
   }

   public static double equivalentKt(double var0) {
      return Math.max(0.0, var0) * 1.0E-6 / 0.5;
   }

   public CloudModel(BlastSource var1, CloudModel.Air var2, double var3, double var5) {
      this(var1, var2, BlastTarget.SOIL, var3, var5, 0.0, GroundDust.Ground.BARE);
   }

   private CloudModel(BlastSource var1, CloudModel.Air var2, BlastTarget var3, double var4, double var6, double var8, GroundDust.Ground var10) {
      boolean var11 = var3.family() == BlastTarget.Family.WATER;
      this.source = var1;
      this.air = var2;
      this.target = var3;
      this.hob = Math.max(0.0, var8);
      double var12 = FuelFireball.ballKg(var1.fuelKg());
      double var14 = var12 * var1.fuel().heatJPerKg * 0.7;
      double var16 = var1.chargeKg() * HE_HEAT + var14;
      this.buoyancy = 9.80665 * var16 / 354748.66874999995;
      boolean var18 = !var1.underground() && var1.chargeKg() > 0.0 && var3.family() != BlastTarget.Family.AIR;
      double var19 = var18 ? var4 * 0.5 : 0.0;
      this.dust = var4 - var19;
      this.soot = var1.chargeKg() * var1.explosive().freeCarbon() * 0.2 + var12 * var1.fuel().sootYield;
      this.fuelBall = FuelFireball.diameter(var12);
      this.fuelBallSeconds = FuelFireball.seconds(var12);
      this.heBall = 1.7 * Math.cbrt(var1.chargeKg());
      this.heBallSeconds = 0.2 * Math.pow(var1.chargeKg(), 0.35);
      this.burnSeconds = Math.max(this.fuelBallSeconds, this.heBallSeconds);
      double var21 = var1.fuelKg() > 0.0 ? FUEL_BALL_K : 1500.0;
      this.thermal = new Thermal(this.buoyancy, 9.80665 * (1.0 - 288.15 / var21), var6, var2.lifted(this.hob));
      this.maxRise = this.thermal.maxRise;
      this.topZ = this.thermal.topZ;
      this.topR = this.thermal.topR;
      this.topSeconds = this.thermal.topSeconds;
      boolean var23 = var1.fuelKg() > 0.0 && this.fuelBallSeconds >= this.heBallSeconds;
      this.burnRadius = var23 ? 0.5 * this.fuelBall : this.heBall;
      this.burnHeight = this.onGround(this.burnRadius) + this.lift(this.burnSeconds);
      this.cooling = new Thermal(
         this.buoyancy, 9.80665 * (1.0 - 288.15 / (var23 ? FUEL_BALL_K : 1500.0)), Math.max(this.burnRadius, var6), var2.lifted(this.hob)
      );
      this.fireSeconds = this.glowEnd();
      this.radiation = FireballRadiation.of(this);
      this.pool = var11 ? FuelPool.NONE : FuelPool.of(var1.fuel(), var1.fuelKg(), var1.chargeKg());
      this.poolKg = this.pool.kg();
      this.poolRadius = this.pool.radius();
      this.poolSeconds = this.pool.seconds();
      this.poolWatts = this.pool.watts();
      this.ground = new GroundDust(var11 ? 0.0 : var1.chargeKg(), this.hob, this.heBall, var10, var2);
      this.crushed = GroundDust.skirt(var11 ? 0.0 : var1.chargeKg(), var3.atFace() ? 0.0 : this.hob, var19, var10, var2);
      this.life = Math.max(this.lifeSeconds(), Math.min(3600.0, Math.max(this.ground.life, this.crushed.life)));
      this.shear(Math.min(1.0, this.life));
   }

   public static CloudModel buried(BlastSource var0, CloudModel.Air var1, BuriedBlast var2, boolean var3) {
      return buried(var0, var1, var2, var3, GroundDust.Ground.BARE);
   }

   public static CloudModel buried(BlastSource var0, CloudModel.Air var1, BuriedBlast var2, boolean var3, GroundDust.Ground var4) {
      return new CloudModel(
         var0,
         var1,
         var3 ? BlastTarget.of(GroundMaterial.WATER, var0.chargeKg(), 0.0) : BlastTarget.SOIL,
         var3 ? 0.0 : var2.craterVolume(CraterModel.Soil.DRY) * 1600.0 * 0.02,
         0.5,
         0.0,
         var4
      );
   }

   public static CloudModel dust(BlastSource var0, CloudModel.Air var1, double var2, double var4) {
      return new CloudModel(var0, var1, var2 * 1600.0 * 0.02, var4);
   }

   public static double glowShare(double var0) {
      double var2 = Math.max(0.0, Math.min(1.0, (var0 - 798.0) / 402.0));
      return var2 * var2 * (3.0 - 2.0 * var2);
   }

   public static double glowShare(double var0, double var2) {
      double var4 = glowShare(var0);
      if (var4 <= 0.0) {
         return 0.0;
      } else {
         double var6 = glowLuminance(var0);
         double var8 = 0.1 * Math.max(var2, 0.0);
         if (var8 <= 0.0) {
            return var4;
         } else {
            double var10 = -Math.log(0.02);
            double var12 = Math.max(0.0, Math.min(1.0, (Math.log(var6 / var8) + var10) / (2.0 * var10)));
            return var4 * var12 * var12 * (3.0 - 2.0 * var12);
         }
      }
   }

   static double glowLuminance(double var0) {
      if (var0 <= 798.0) {
         return 0.0;
      } else {
         double var2 = Math.min(GLOW_LOG.length - 1.001, (var0 - 798.0) / 10.0);
         int var4 = (int)var2;
         return Math.exp(GLOW_LOG[var4] + (GLOW_LOG[var4 + 1] - GLOW_LOG[var4]) * (var2 - var4));
      }
   }

   double handoff(double var1) {
      if (var1 <= this.burnSeconds) {
         return 0.0;
      } else if (!(var1 >= this.fireSeconds) && !(this.fireSeconds <= this.burnSeconds)) {
         double var3 = (var1 - this.burnSeconds) / (this.fireSeconds - this.burnSeconds);
         return var3 * var3 * (3.0 - 2.0 * var3);
      } else {
         return 1.0;
      }
   }

   double coolKelvin(double var1) {
      return this.cooling.kelvin(var1 - this.burnSeconds);
   }

   private double glowEnd() {
      double var1 = this.burnSeconds;

      while (var1 < this.burnSeconds + 120.0 && this.coolKelvin(var1) > 798.0) {
         var1 += 0.05;
      }

      return var1;
   }

   public double height(double var1) {
      return this.thermal.height(var1);
   }

   public double radius(double var1) {
      return this.thermal.radius(var1);
   }

   public double rise(double var1) {
      return this.thermal.rise(var1);
   }

   public double driftX(double var1) {
      return this.thermal.driftX(var1);
   }

   public double driftZ(double var1) {
      return this.thermal.driftZ(var1);
   }

   public double shear(double var1) {
      if (var1 <= 0.0) {
         return 0.0;
      } else {
         double[] var3 = this.shearTable;
         if (var3 == null) {
            int var4 = (int)Math.ceil(Math.min(this.life, 3600.0) / 0.5) + 2;
            var3 = new double[var4];
            double var5 = Math.hypot(this.air.windX(), this.air.windZ());

            for (int var7 = 1; var7 < var4; var7++) {
               double var8 = (var7 - 0.5) * 0.5;
               double var10 = this.height(var8) + this.hob;
               double var12 = this.sigmaV(var8);
               var3[var7] = var3[var7 - 1] + 0.5 * var5 * (this.air.wind(var10 + var12) - this.air.wind(Math.max(var10 - var12, 1.0))) * 0.5;
            }

            this.shearTable = var3;
         }

         double var14 = var1 / 0.5;
         int var6 = (int)Math.min((double)(var3.length - 2), Math.floor(var14));
         return var3[var6] + (var3[var6 + 1] - var3[var6]) * Math.min(1.0, var14 - var6);
      }
   }

   public double kelvin(double var1) {
      double var3 = this.thermal.kelvin(var1);
      if (var1 < this.fuelBallSeconds) {
         return Math.max(var3, FUEL_BALL_K);
      } else if (var1 < this.heBallSeconds) {
         return Math.max(var3, this.heBallKelvin(var1));
      } else {
         return var1 < this.fireSeconds ? Math.max(var3, this.coolKelvin(var1)) : var3;
      }
   }

   public double heBallKelvin(double var1) {
      double var3 = Math.min(1.0, var1 / Math.max(this.heBallSeconds, 1.0E-6));
      return 3000.0 + -1500.0 * var3;
   }

   public double ballRadius(double var1) {
      if (var1 >= this.burnSeconds) {
         return var1 < this.fireSeconds
            ? this.cooling.radius(var1 - this.burnSeconds) + (this.burnRadius - this.cooling.radius(0.0)) * (1.0 - this.handoff(var1))
            : 0.0;
      } else {
         return Math.max(this.fuelBallRadius(var1), this.heBallRadius(var1));
      }
   }

   public double ballKelvin(double var1) {
      if (var1 < this.heBallSeconds) {
         return this.heBallKelvin(var1);
      } else if (var1 < this.fuelBallSeconds) {
         return FUEL_BALL_K;
      } else {
         return var1 < this.fireSeconds ? this.coolKelvin(var1) : 0.0;
      }
   }

   public double heBallRadius(double var1) {
      return var1 < this.heBallSeconds ? this.heBall * (0.3 + 0.7 * (1.0 - Math.exp(-var1 / (0.05 * this.heBallSeconds)))) : 0.0;
   }

   public double fuelBallRadius(double var1) {
      return FuelFireball.radius(this.fuelBall, this.fuelBallSeconds, var1);
   }

   public void ballLight(double var1, double[] var3) {
      Arrays.fill(var3, 0, 4, 0.0);
      double var4 = this.ballRadius(var1);
      if (!(var4 <= 0.0)) {
         if (var1 >= this.burnSeconds) {
            BlackBody.light(this.coolKelvin(var1), var3);

            for (int var6 = 0; var6 < 4; var6++) {
               var3[var6] *= this.radiation.cooling();
            }
         } else {
            double[] var14 = this.light;
            double var7 = this.heBallRadius(var1);
            double var9 = this.fuelBallRadius(var1);
            if (var7 > 0.0) {
               BlackBody.light(this.heBallKelvin(var1), var14);
               double var11 = this.radiation.he(var1, var7, this.heBallKelvin(var1));

               for (int var13 = 0; var13 < 4; var13++) {
                  var3[var13] += var14[var13] * var11 * var7 * var7 / (var4 * var4);
               }
            }

            if (var9 > 0.0) {
               BlackBody.light(FUEL_BALL_K, var14);

               for (int var15 = 0; var15 < 4; var15++) {
                  var3[var15] += var14[var15] * this.radiation.fuel() * var9 * var9 / (var4 * var4);
               }
            }
         }
      }
   }

   public void emittedLight(double var1, double[] var3) {
      this.ballLight(var1, var3);
      double var4 = glowShare(this.ballKelvin(var1));

      for (int var6 = 0; var6 < 4; var6++) {
         var3[var6] *= var4;
      }
   }

   public double fuelBallHeight(double var1) {
      double var3 = this.fuelBallRadius(var1);
      return var3 <= 0.0 ? 0.0 : this.onGround(var3) + this.lift(var1);
   }

   public double heBallHeight(double var1) {
      double var3 = this.heBallRadius(var1);
      return var3 <= 0.0 ? 0.0 : this.onGround(var3) + this.lift(var1);
   }

   double onGround(double var1) {
      return FuelFireball.onGround(var1, this.hob);
   }

   double lift(double var1) {
      return FuelFireball.lift(this.fuelBall, this.fuelBallSeconds, var1, this.hob);
   }

   public double ballHeight(double var1) {
      return var1 >= this.burnSeconds
         ? this.burnHeight + this.cooling.height(var1 - this.burnSeconds) - this.cooling.height(0.0)
         : this.onGround(Math.max(this.fuelBallRadius(var1), this.heBallRadius(var1))) + this.lift(var1);
   }

   public double ballX(double var1) {
      return this.driftX(var1);
   }

   public double ballZ(double var1) {
      return this.driftZ(var1);
   }

   public double poolShare(double var1) {
      return this.pool.share(var1);
   }

   static double spreadH(int var0, double var1) {
      double[] var3 = new double[]{0.22, 0.16, 0.11, 0.08, 0.06, 0.04};
      return var3[var0] * var1 / Math.sqrt(1.0 + 1.0E-4 * var1);
   }

   static double spreadV(int var0, double var1) {
      return switch (var0) {
         case 0 -> 0.2 * var1;
         case 1 -> 0.12 * var1;
         case 2 -> 0.08 * var1 / Math.sqrt(1.0 + 2.0E-4 * var1);
         case 3 -> 0.06 * var1 / Math.sqrt(1.0 + 0.0015 * var1);
         case 4 -> 0.03 * var1 / (1.0 + 3.0E-4 * var1);
         default -> 0.016 * var1 / (1.0 + 3.0E-4 * var1);
      };
   }

   public double sigmaH(double var1) {
      return this.thermal.sigmaH(var1);
   }

   public double sigmaV(double var1) {
      return this.thermal.sigmaV(var1);
   }

   public double tau(double var1) {
      double var3 = 10000.0 * this.soot + DustModel.K_MIX * this.capDust(var1);
      return var3 / ((Math.PI * 2) * this.sigmaH(var1) * this.sigmaV(var1));
   }

   double capDust(double var1) {
      return (this.dust + this.ground.underBall(var1)) * DustModel.extinctionAloft(var1 / Math.max(this.height(var1), 1.0))
         + this.ground.drawn(this.stemEntered(var1));
   }

   public double capMatterShare(double var1) {
      double var3 = this.capDust(var1);
      return var3 > 0.0 ? this.dust * DustModel.extinctionAloft(var1 / Math.max(this.height(var1), 1.0)) / var3 : 1.0;
   }

   double stemEntered(double var1) {
      double var3 = this.height(var1) - 1.5 * this.sigmaV(var1);
      double var5 = 0.3;
      if (!(var3 <= 0.0) && !(var5 * (this.height(var1) - this.height(0.0)) < var3)) {
         double var7 = 0.0;
         double var9 = var1;

         for (int var11 = 0; var11 < 30; var11++) {
            double var12 = 0.5 * (var7 + var9);
            if (var5 * (this.height(var1) - this.height(var12)) >= var3) {
               var7 = var12;
            } else {
               var9 = var12;
            }
         }

         return var7;
      } else {
         return 0.0;
      }
   }

   double stemTop(double var1) {
      double var3 = this.ground.drawnFrom;
      return !(var1 > var3) ? 0.0 : 0.3 * Math.max(0.0, this.height(var1) - this.height(var3));
   }

   private double lifeSeconds() {
      double var1 = 0.0;
      double var3 = 3600.0;
      if (this.tau(var3) >= 0.02) {
         return var3;
      } else if (this.tau(1.0) < 0.02) {
         return Math.max(this.fireSeconds, 1.0);
      } else {
         var1 = 1.0;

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

   double fade(double var1) {
      if (var1 >= this.life) {
         return 0.0;
      } else {
         return this.life < 3600.0 ? 1.0 : Math.min(1.0, (this.life - var1) / (0.1 * this.life));
      }
   }

   public void condensationBounds(double var1, SmokeBounds var3) {
      this.condensationModel().bounds(var1, var3);
   }

   public void bounds(double var1, double var3, double var5, SmokeBounds var7) {
      if (!(var1 < 0.0) && !(var1 >= this.life)) {
         double var8 = this.driftX(var1);
         double var10 = this.driftZ(var1);
         double var12 = this.height(var1);
         double var14 = this.sigmaH(var1);
         double var16 = this.sigmaV(var1);
         double var18 = this.heBallRadius(var1);
         double var20 = this.fuelBallRadius(var1);
         if (var18 > 0.0) {
            var7.puff(var8, this.heBallHeight(var1), var10, var18 / Math.sqrt(5.0), var18 / Math.sqrt(5.0));
         }

         if (var20 > 0.0) {
            var7.puff(var8, this.fuelBallHeight(var1), var10, var20 / Math.sqrt(5.0), var20 / Math.sqrt(5.0));
         }

         if (var18 <= 0.0 && var20 <= 0.0) {
            double var22 = this.shear(var1);
            double var24 = Math.hypot(this.air.windX(), this.air.windZ());
            double var26 = var24 > 0.0 ? this.air.windX() / var24 : 0.0;
            double var28 = var24 > 0.0 ? this.air.windZ() / var24 : 0.0;
            double var30 = this.handoff(var1);
            double var32 = this.ballRadius(var1) / Math.sqrt(5.0);
            double var34 = this.ballHeight(var1);

            for (double var39 : LAYER_Q) {
               var7.puff(
                  var8 + var30 * var26 * var39 * var22,
                  var34 + var30 * (var12 + var39 * var16 - var34),
                  var10 + var30 * var28 * var39 * var22,
                  var32 + var30 * (var14 - var32),
                  var32 + var30 * (0.85 * var16 - var32)
               );
            }
         }

         double var41 = var12 - 1.5 * var16 + this.hob;
         double var42 = Math.max(0.35 * var14, 1.0);
         double var43 = Math.min(var42, 0.5 * var41);
         double var44 = Math.min(var41, var43 + this.stemTop(var1));
         if (var41 > 2.0 && var44 > var43) {
            for (int var45 = 0; var45 <= 6; var45++) {
               double var31 = var43 + (var44 - var43) * var45 / 6.0;
               double var33 = this.air.wind(var31) / this.air.wind(var12 + this.hob);
               var7.puff(var8 * var33, var31 - this.hob, var10 * var33, var42, var42);
            }
         }

         this.ground.bounds(var1, var3, var5, var7);
         this.crushed.bounds(var1, var3, var5, var7);
      }
   }

   public void maintain(double var1) {
      if (!(var1 <= 0.0) && !(var1 >= this.life)) {
         this.ground.maintain(var1);
         this.crushed.maintain(var1);
      }
   }

   public void blobs(double var1, CloudModel.Blobs var3) {
      if (!(var1 < 0.0) && !(var1 >= this.life)) {
         double var4 = this.fade(var1);
         double var6 = this.driftX(var1);
         double var8 = this.driftZ(var1);
         double var10 = this.height(var1);
         double var12 = this.sigmaH(var1);
         double var14 = this.sigmaV(var1);
         double var16 = this.kelvin(var1);
         double var18 = this.rise(var1);
         double var20 = this.stemEntered(var1);
         double var22 = Math.max(0.0, this.ground.drawn(var1) - this.ground.drawn(var20));
         double var24 = var10 - 1.5 * var14 + this.hob;
         double var26 = Math.max(0.35 * var12, 1.0);
         double var28 = Math.min(var26, 0.5 * var24);
         double var30 = Math.min(var24, var28 + this.stemTop(var1));
         boolean var32 = var24 > 2.0 && var22 > 0.0 && var30 > var28;
         double var33 = this.capDust(var1) + (var32 ? 0.0 : var22);
         double var35 = this.heBallRadius(var1);
         double var37 = this.fuelBallRadius(var1);
         double var39 = this.heSoot();
         double var41 = this.sootBurnt(var1) - var39;
         if (!(var35 > 0.0) && !(var37 > 0.0)) {
            double var78 = this.shear(var1);
            double var45 = this.air.windX();
            double var47 = this.air.windZ();
            double var49 = Math.hypot(var45, var47);
            double var51 = var49 > 0.0 ? var45 / var49 : 0.0;
            double var53 = var49 > 0.0 ? var47 / var49 : 0.0;
            double var55 = this.handoff(var1);
            double var57 = this.ballRadius(var1) / Math.sqrt(5.0);
            double var59 = this.ballHeight(var1);

            for (int var61 = 0; var61 < 3; var61++) {
               int var62 = LAYER_ORDER[var61];
               double var63 = LAYER_Q[var62];
               double var65 = LAYER_W[var62] * var4;
               double var67 = var55 * var51 * var63 * var78;
               double var69 = var55 * var53 * var63 * var78;
               double var71 = var59 + var55 * (var10 + var63 * var14 - var59);
               var3.blob(
                  var6 + var67,
                  var71,
                  var8 + var69,
                  var57 + var55 * (var12 - var57),
                  var57 + var55 * (0.85 * var14 - var57),
                  this.soot * var65,
                  var33 * var65,
                  0.0,
                  var16,
                  var18
               );
            }
         } else {
            boolean var43 = var35 > var37;
            if (var35 > 0.0) {
               double var44 = var35 / Math.sqrt(5.0);
               var3.blob(
                  var6,
                  this.heBallHeight(var1),
                  var8,
                  var44,
                  var44,
                  (var37 > 0.0 ? var39 : var39 + var41) * var4,
                  var43 ? var33 * var4 : 0.0,
                  0.0,
                  Math.max(var16, this.heBallKelvin(var1)),
                  var18
               );
            }

            if (var37 > 0.0) {
               double var80 = var37 / Math.sqrt(5.0);
               var3.blob(
                  var6,
                  this.fuelBallHeight(var1),
                  var8,
                  var80,
                  var80,
                  (var35 > 0.0 ? var41 : var39 + var41) * var4,
                  var43 ? 0.0 : var33 * var4,
                  0.0,
                  Math.max(var16, FUEL_BALL_K),
                  var18
               );
            }
         }

         if (var32) {
            double var79 = var22 * var4 / (var30 - var28);
            double var81 = this.air.wind(var28) / this.air.wind(var10 + this.hob);
            double var82 = var6 * var81;
            double var83 = var28 - this.hob;
            double var84 = var8 * var81;

            for (int var85 = 1; var85 <= 6; var85++) {
               double var54 = var85 / 6.0;
               double var56 = var28 + var54 * (var30 - var28);
               double var58 = this.air.wind(var56) / this.air.wind(var10 + this.hob);
               double var60 = var6 * var58;
               double var86 = var56 - this.hob;
               double var64 = var8 * var58;
               double var66 = var60 - var82;
               double var68 = var86 - var83;
               double var70 = var64 - var84;
               double var72 = Math.sqrt(var66 * var66 + var68 * var68 + var70 * var70);
               double var74 = var72 > 0.0 ? var79 * var68 / var72 : 0.0;
               double var76 = var54 - 0.08333333333333333;
               var3.tube(
                  var82,
                  var83,
                  var84,
                  var26,
                  var74,
                  var60,
                  var86,
                  var64,
                  var26,
                  var74,
                  this.inBall(var1, 0.5 * (var82 + var60), 0.5 * (var83 + var86), 0.5 * (var84 + var64), 288.15 + (var16 - 288.15) * var76 * 0.5),
                  var18 * var76
               );
               var82 = var60;
               var83 = var86;
               var84 = var64;
            }
         }

         this.ground
            .blobs(
               var1,
               var4,
               (var4x, var6x, var8x, var10x, var12x, var14x) -> var3.ground(
                  var4x, var6x, var8x, var10x, var12x, var14x, this.inBall(var1, var4x, var6x, var8x, 288.15)
               )
            );
         this.crushed
            .blobs(
               var1,
               var4,
               (var4x, var6x, var8x, var10x, var12x, var14x) -> var3.crushed(
                  var4x, var6x, var8x, var10x, var12x, var14x, this.inBall(var1, var4x, var6x, var8x, 288.15)
               )
            );
      }
   }

   double heSoot() {
      return this.source.chargeKg() * this.source.explosive().freeCarbon() * 0.2;
   }

   public double sootBurnt(double var1) {
      double var3 = this.heSoot();
      return !(this.fuelBallSeconds <= 0.0) && !(var1 >= this.fuelBallSeconds)
         ? var3 + (this.soot - var3) * Math.max(0.0, var1) / this.fuelBallSeconds
         : this.soot;
   }

   private double inBall(double var1, double var3, double var5, double var7, double var9) {
      double var11 = this.ballRadius(var1);
      double var13 = this.ballKelvin(var1);
      if (!(var11 <= 0.0) && !(var13 <= var9)) {
         double var15 = var3 - this.ballX(var1);
         double var17 = var5 - this.ballHeight(var1);
         double var19 = var7 - this.ballZ(var1);
         double var21 = Math.sqrt(var15 * var15 + var17 * var17 + var19 * var19);
         double var23 = Math.max(0.0, Math.min(1.0, (1.2 * var11 - var21) / (0.4 * var11)));
         return var9 + (var13 - var9) * var23 * var23 * (3.0 - 2.0 * var23);
      } else {
         return var9;
      }
   }

   public double condensation() {
      return this.condensationModel().reach;
   }

   public double condensationSeconds() {
      return this.condensationModel().life;
   }

   public void condensation(double var1, CloudModel.Blobs var3) {
      double var4 = this.ballRadius(var1);
      double var6 = this.ballX(var1);
      double var8 = this.ballHeight(var1);
      double var10 = this.ballZ(var1);
      this.condensationModel().blobs(var1, (var9, var11, var13, var15, var17, var19, var21, var23, var25, var27) -> {
         double var29 = var9 - var6;
         double var31 = var11 - var8;
         double var33 = var13 - var10;
         double var35 = Math.sqrt(var29 * var29 + var31 * var31 + var33 * var33);
         double var37 = Math.max(0.0, Math.min(1.0, (var35 - var4) / Math.max(var15, 1.0E-6)));
         var3.blob(var9, var11, var13, var15, var17, var19, var21, var23 * var37 * var37 * (3.0 - 2.0 * var37), var25, var27);
      });
   }

   private Condensation condensationModel() {
      if (this.condensation == null) {
         this.condensation = new Condensation(this.source.chargeKg(), this.source.surface(), this.air.humidity());
      }

      return this.condensation;
   }

   public double groundTauForTest(double var1) {
      return this.ground.tau(var1);
   }

   static {
      double var0 = 72.06225680933852;
      double var2 = Math.pow(var0, 4.0) * 0.285 * 0.285 * 0.285 * N_STANDARD * N_STANDARD / 8.0;
      HE_HEAT = (Math.PI * 4.0 / 3.0) * var2 * 1.225 * 1005.0 * 288.15 / 9.80665;

      for (int var4 = 0; var4 < GLOW_LOG.length; var4++) {
         GLOW_LOG[var4] = Math.log(BlackBody.luminance(798.0 + 10.0 * var4));
      }
   }

   public record Air(double n, double windX, double windZ, double shear, int spread, double humidity, LocalWind site, double lift) {
      public static final CloudModel.Air STANDARD = of(com.flpv.inbound.util.Air.CALM, 0.5);

      public Air(double var1, double var3, double var5, double var7, int var9, double var10) {
         this(var1, var3, var5, var7, var9, var10, LocalWind.OPEN);
      }

      public Air(double var1, double var3, double var5, double var7, int var9, double var10, LocalWind var12) {
         this(var1, var3, var5, var7, var9, var10, var12, 0.0);
      }

      public CloudModel.Air lifted(double var1) {
         return new CloudModel.Air(this.n, this.windX, this.windZ, this.shear, this.spread, this.humidity, this.site, this.lift + var1);
      }

      public static CloudModel.Air of(com.flpv.inbound.util.Air var0, double var1) {
         return of(var0, var1, LocalWind.OPEN);
      }

      public static CloudModel.Air of(com.flpv.inbound.util.Air var0, double var1, LocalWind var3) {
         double var4 = var0.stability();
         double var6 = var0.wind().at(10.0, Stability.alpha(var4));
         return new CloudModel.Air(var0.brunt(), var6 * var0.wind().x(), var6 * var0.wind().z(), Stability.alpha(var4), (int)Math.round(var4), var1, var3);
      }

      public double wind(double var1) {
         return Math.pow(Math.max(var1, 1.0) / 10.0, this.shear) * this.site.factor(var1 + this.lift);
      }
   }

   public interface Blobs {
      void blob(double var1, double var3, double var5, double var7, double var9, double var11, double var13, double var15, double var17, double var19);

      default void ground(double var1, double var3, double var5, double var7, double var9, double var11, double var13) {
         this.blob(var1, var3, var5, var7, var9, 0.0, var11, 0.0, var13, 0.0);
      }

      default void crushed(double var1, double var3, double var5, double var7, double var9, double var11, double var13) {
         this.blob(var1, var3, var5, var7, var9, 0.0, var11, 0.0, var13, 0.0);
      }

      default void tube(
         double var1,
         double var3,
         double var5,
         double var7,
         double var9,
         double var11,
         double var13,
         double var15,
         double var17,
         double var19,
         double var21,
         double var23
      ) {
         double var25 = var11 - var1;
         double var27 = var13 - var3;
         double var29 = var15 - var5;
         double var31 = Math.sqrt(var25 * var25 + var27 * var27 + var29 * var29);
         int var33 = (int)Math.max(1.0, Math.ceil(var31 / Math.max(Math.min(var7, var17), 0.001)));

         for (int var34 = 0; var34 < var33; var34++) {
            double var35 = (var34 + 0.5) / var33;
            double var37 = var7 + (var17 - var7) * var35;
            this.blob(
               var1 + var25 * var35,
               var3 + var27 * var35,
               var5 + var29 * var35,
               var37,
               var37,
               0.0,
               (var9 + (var19 - var9) * var35) * var31 / var33,
               0.0,
               var21,
               var23
            );
         }
      }
   }
}
