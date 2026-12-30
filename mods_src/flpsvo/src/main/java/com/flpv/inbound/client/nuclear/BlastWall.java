package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.model.CloudModel;
import com.flpv.inbound.nuclear.model.DustModel;
import com.flpv.inbound.nuclear.model.FireballModel;
import com.flpv.inbound.nuclear.model.HobBlast;
import com.flpv.inbound.nuclear.model.WaterModel;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;

public final class BlastWall {
   static final double TILE = 0.9;
   static final double CARRY = Math.exp(-1.0);
   static final double HANDOFF_FROM = 1.0;
   static final double HANDOFF_TO = 1.5;
   static final double GONE = 0.001;
   private static final int NODES = 256;
   static final double WILSON_AT = 0.93;
   static final double WILSON_WIDTH = 0.06;
   static final double WILSON_TAU = 0.5;
   public static final int SLOT = 20;
   private final Detonation d;
   private final double hob;
   private final double ys;
   private final double tableM;
   private final double[] lifted = new double[256];
   private final double[] phaseEnd = new double[256];
   private final double lastPositive;
   private final boolean humid;
   private final double tileM;

   public BlastWall(Detonation var1) {
      this(var1, CloudModel.wilsonCloud(humidity(var1)));
   }

   BlastWall(Detonation var1, boolean var2) {
      this.d = var1;
      this.humid = var2;
      this.hob = Math.max(0.0, var1.hobMetres());
      this.ys = Math.cbrt(var1.yieldKt() / 15.0);
      this.tableM = Math.max(1.0, HobBlast.rangeFor(0.2, this.hob, var1.yieldKt()));
      double var3 = 0.0;
      double var5 = 0.0;

      for (int var7 = 0; var7 < 256; var7++) {
         double var8 = this.tableM * var7 / 255.0;
         DustModel.Column var10 = DustModel.column(var8, this.hob, var1.yieldKt(), var1.surface(), var1.visibility(), DustModel.Surface.REFERENCE);
         this.lifted[var7] = var10.lifted();
         var3 = var10.positive();
         var5 = Math.max(var5, var10.first());
         this.phaseEnd[var7] = this.arrival(var8) + var3;
         if (var7 > 0) {
            this.phaseEnd[var7] = Math.max(this.phaseEnd[var7], this.phaseEnd[var7 - 1]);
         }
      }

      this.lastPositive = var3;
      this.tileM = 0.9 * var5;
   }

   static double humidity(Detonation var0) {
      ClientLevel var1 = Minecraft.getInstance().level;
      if (var1 == null) {
         return 0.5;
      } else {
         BlockPos var2 = new BlockPos(Mth.floor(var0.burst().x), NukeWater.surfaceBlock(var0.groundY()), Mth.floor(var0.burst().z));
         return !var1.getFluidState(var2).isEmpty() ? 1.0 : ((Biome)var1.getBiome(var2).value()).getModifiedClimateSettings().downfall();
      }
   }

   private double at(double[] var1, double var2) {
      double var4 = Math.max(0.0, var2) / this.tableM * 255.0;
      if (var4 >= 255.0) {
         return 0.0;
      } else {
         int var6 = (int)var4;
         return Mth.lerp(var4 - var6, var1[var6], var1[var6 + 1]);
      }
   }

   private double arrival(double var1) {
      return this.d.arrivalTicks(this.d.slantOf(this.d.blocks(var1))) / (20.0F * this.d.scale());
   }

   double shock(double var1) {
      if (var1 <= 0.0) {
         return 0.0;
      } else {
         double var3 = this.d.metres(this.d.frontRadius(var1 * 20.0 * this.d.scale()));
         return Math.sqrt(Math.max(0.0, var3 * var3 - this.hob * this.hob));
      }
   }

   double head(double var1) {
      return this.shock(var1);
   }

   double length(double var1) {
      double var3 = this.shock(var1);
      double var5 = var3 - this.tail(var1);
      double var7 = this.underBall(var1);
      if (var7 > 0.0) {
         var5 = Math.min(var5, (var3 - var7) / 1.5);
      }

      return Math.max(0.001, var5);
   }

   double underBall(double var1) {
      return FireballModel.groundRadius(var1, this.hob, this.d.yieldKt(), this.d.surface());
   }

   private double back(double var1) {
      return Math.max(0.0, this.shock(var1) - this.length(var1));
   }

   private double backSeconds(double var1) {
      double var3 = this.back(var1);
      return Mth.clamp(var1 - this.arrival(var3), 0.0, HobBlast.positivePhaseSeconds(var3, this.hob, this.d.yieldKt()));
   }

   double backAge(double var1) {
      double var3 = this.back(var1);
      return Mth.clamp((var1 - this.arrival(var3)) / Math.max(1.0E-9, HobBlast.positivePhaseSeconds(var3, this.hob, this.d.yieldKt())), 0.0, 1.0);
   }

   double tail(double var1) {
      if (var1 <= this.phaseEnd[0]) {
         return 0.0;
      } else if (var1 >= this.phaseEnd[255]) {
         return Math.max(this.tableM, this.shock(var1 - this.lastPositive));
      } else {
         int var3 = 0;
         int var4 = 255;

         while (var4 - var3 > 1) {
            int var5 = var3 + var4 >>> 1;
            if (this.phaseEnd[var5] <= var1) {
               var3 = var5;
            } else {
               var4 = var5;
            }
         }

         double var7 = (var1 - this.phaseEnd[var3]) / Math.max(1.0E-12, this.phaseEnd[var4] - this.phaseEnd[var3]);
         return this.tableM * (var3 + Mth.clamp(var7, 0.0, 1.0)) / 255.0;
      }
   }

   double height(double var1) {
      return Math.max(0.001, DustModel.waveTop(this.back(var1), this.hob, this.d.yieldKt(), this.backSeconds(var1)));
   }

   private double sigma(double var1, double var3) {
      return this.at(this.lifted, var1) / (PallField.column(0.0) * Math.max(var3, 0.001));
   }

   static double[] origin(double var0, double var2, double var4, double var6, double var8, double var10) {
      double var12 = Mth.clamp(var4 / Math.max(var8, 0.001), 0.0, 1.0);
      double var14 = var10 * carriedShare(var6) * Math.pow(var12, 0.14285714285714285);
      double var16 = Math.max(Math.hypot(var0, var2), 0.001);
      return new double[]{var0 - var0 / var16 * var14, var4 - var14 * (0.02 + 0.06 * var12), var2 - var2 / var16 * var14};
   }

   double wind(double var1) {
      return this.d.groundWind(this.d.blocks(Math.max(0.0, var1)));
   }

   double carried(double var1) {
      double var3 = Math.max(0.0, this.head(var1) - 0.5 * this.length(var1));
      return CARRY * this.wind(var3) * HobBlast.positivePhaseSeconds(var3, this.hob, this.d.yieldKt());
   }

   static double carriedShare(double var0) {
      return var0 <= 0.0 ? 0.0 : var0 * Math.exp(1.0 - var0);
   }

   double sigmas(double var1, double[] var3) {
      double var4 = this.head(var1);
      double var6 = this.length(var1);
      double var8 = this.height(var1);
      if (var4 <= this.underBall(var1)) {
         Arrays.fill(var3, 0, 3, 0.0);
         return 0.0;
      } else {
         double var10 = this.backAge(var1);
         var3[0] = var10 * this.sigma(var4, var8);
         var3[1] = DustModel.lifted(var10) * this.sigma(Math.max(0.0, var4 - var6), var8);
         var3[2] = 0.0652 * WaterModel.spray(this.wind(Math.max(0.0, var4 - 0.5 * var6)));
         return Math.max(var3[0], Math.max(var3[1], var3[2]));
      }
   }

   public BlastWall.Wall wall(double var1) {
      double[] var3 = new double[3];
      return !(var1 <= 0.0) && !(this.sigmas(var1, var3) < 0.001)
         ? new BlastWall.Wall(this.d.blocks(this.head(var1)), this.d.blocks(this.height(var1)), Math.min(1.0, Math.max(var3[0], var3[1]) / 0.0978))
         : BlastWall.Wall.NONE;
   }

   public boolean slot(double var1, float[] var3) {
      Arrays.fill(var3, 0, 20, 0.0F);
      boolean var4 = false;
      double[] var5 = new double[3];
      double var6 = var1 > 0.0 ? this.sigmas(var1, var5) : 0.0;
      if (var6 >= 0.001) {
         var4 = true;
         double var8 = this.head(var1);
         double var10 = this.length(var1);
         double var12 = this.height(var1);
         var3[0] = (float)this.d.blocks(var8);
         var3[1] = (float)this.d.blocks(var10);
         var3[2] = (float)this.d.blocks(var12);
         var3[3] = (float)(var6 / this.d.scale());
         var3[4] = (float)this.d.blocks(this.carried(var1));
         double var14 = this.wind(Math.max(0.0, var8 - 0.5 * var10));
         double var16 = this.underBall(var1);
         double var18 = Math.max(0.0, var8 - this.head(Math.max(0.0, var1 - 0.5)));
         if (var16 > 0.0) {
            var18 = Math.min(var18, Math.max(0.0, var8 - var16 - 1.5 * var10));
         }

         var3[5] = (float)this.d.blocks(var18);
         var3[6] = (float)Mth.clamp(WaterModel.sprayHeight(var14) / Math.max(1.0, var12), 0.15, 1.0);
         var3[7] = (float)(var5[2] / this.d.scale());
         var3[8] = (float)this.backAge(var1);
         var3[11] = (float)Math.max(1.0, this.d.blocks(this.tileM));
         var3[14] = (float)(var5[0] / var6);
         var3[15] = (float)(var5[1] / var6);
      }

      double var20 = this.wilson(var1);
      if (var20 > 0.0) {
         var4 = true;
         double var21 = this.d.metres(this.d.frontRadius(var1 * 20.0 * this.d.scale()));
         double var22 = 0.06 * var21;
         var3[16] = (float)this.d.blocks(0.93 * var21);
         var3[17] = (float)this.d.blocks(var22);
         var3[18] = (float)(0.5 * var20 / (Math.sqrt(Math.PI) * Math.max(0.001, this.d.blocks(var22))));
         var3[19] = (float)this.d.blocks(this.hob);
      }

      return var4;
   }

   double wilson(double var1) {
      return !this.humid ? 0.0 : smooth(0.15 * this.ys, 0.5 * this.ys, var1) * (1.0 - smooth(1.5 * this.ys, 3.5 * this.ys, var1));
   }

   public double reach(double var1) {
      double[] var3 = new double[3];
      return var1 > 0.0 && this.sigmas(var1, var3) >= 0.001 ? this.d.blocks(this.head(var1)) : 0.0;
   }

   public double wilsonReach(double var1) {
      return this.wilson(var1) <= 0.0 ? 0.0 : this.d.blocks(1.05 * this.d.metres(this.d.frontRadius(var1 * 20.0 * this.d.scale())));
   }

   static double top(double var0) {
      return Math.pow(Mth.clamp(var0, 0.0, 1.0), 0.8333333333333334);
   }

   static double shape(double var0) {
      if (var0 <= 0.0) {
         return 0.0;
      } else {
         double var2 = Math.min(var0, 1.0);
         return DustModel.lifted(var2) / Math.pow(Math.max(var2, 1.0E-4), 0.8333333333333334);
      }
   }

   static double handoff(double var0) {
      return 1.0 - smooth(1.0, 1.5, var0);
   }

   static double mean(double var0, double var2, double var4, double var6) {
      double var8 = var0 / Math.max(var4, 0.001);
      if (var8 <= 0.0) {
         return 0.0;
      } else {
         double var10 = var6 * top(var8);
         double var12 = shape(var8) * handoff(var8);
         return var2 < 0.0 ? var12 * smooth(-0.5 * var6, -0.25 * var6, var2) : var12 * PallField.profile(var2 / Math.max(var10, 0.001));
      }
   }

   static double sigma(float[] var0, double var1, double var3, double var5, double var7) {
      if (var0[3] <= 0.0F) {
         return 0.0;
      } else {
         double var9 = var0[0] - Math.hypot(var1, var3);
         double var11 = var0[1];
         double var13 = var0[2];
         if (!(var9 < -1.0) && !(var9 > 1.5 * var11 + var0[5]) && !(var5 > var13) && !(var5 < -0.5 * var13)) {
            double var15 = var0[5] * var7;
            double var17 = var9 - var15;
            double var19 = density(var0, var17, var7);
            return var19 * mean(var17, var5, var11, var13 * (1.0 + (var0[6] - 1.0F) * var7));
         } else {
            return 0.0;
         }
      }
   }

   private static double density(float[] var0, double var1, double var3) {
      double var5 = Mth.clamp(var1 / Math.max((double)var0[1], 0.001), 0.0, 1.0);
      double var7 = var0[3] * (var0[14] + (var0[15] - var0[14]) * var5);
      return var7 + (var0[7] - var7) * var3;
   }

   static double tau(float[] var0, double var1, double var3, double var5, double var7, double var9) {
      if (var0[3] <= 0.0F) {
         return 0.0;
      } else {
         double var11 = var0[0] - Math.hypot(var1, var3);
         double var13 = var0[1];
         double var15 = var0[2] * (1.0 + (var0[6] - 1.0F) * var9);
         double var17 = var0[5] * var9;
         double var19 = var15 * top((var11 - var17) / Math.max(var13, 0.001));
         return simpson(var0, var1, var3, Math.max(var5, -0.5 * var15), Math.min(var7, 0.0), var9)
            + simpson(var0, var1, var3, Math.max(var5, 0.0), Math.min(var7, var19), var9);
      }
   }

   private static double simpson(float[] var0, double var1, double var3, double var5, double var7, double var9) {
      if (!(var7 > var5)) {
         return 0.0;
      } else {
         byte var11 = 16;
         double var12 = (var7 - var5) / var11;
         double var14 = sigma(var0, var1, var3, var5, var9) + sigma(var0, var1, var3, var7, var9);

         for (int var16 = 1; var16 < var11; var16++) {
            var14 += (var16 % 2 == 1 ? 4 : 2) * sigma(var0, var1, var3, var5 + var16 * var12, var9);
         }

         return var14 * var12 / 3.0;
      }
   }

   static double smooth(double var0, double var2, double var4) {
      double var6 = Mth.clamp((var4 - var0) / (var2 - var0), 0.0, 1.0);
      return var6 * var6 * (3.0 - 2.0 * var6);
   }

   public record Wall(double head, double height, double density) {
      static final BlastWall.Wall NONE = new BlastWall.Wall(0.0, 0.0, 0.0);
   }
}
