package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.model.BlastModel;
import com.flpv.inbound.nuclear.model.DustModel;
import com.flpv.inbound.nuclear.model.FireballModel;
import com.flpv.inbound.nuclear.model.ThermalModel;
import com.flpv.inbound.nuclear.model.WaterModel;

public final class PallField {
   public static final double BUMPS = 0.3;
   public static final double MIXED = 0.2;
   public static final int BINS = 128;
   static final double DENSE_VISIBILITY_M = 40.0;
   static final double HAZE_VISIBILITY_M = 900.0;
   static final double GONE_DEPTH = 0.05;
   static final double GONE = 0.0015;
   static final double HAZE_FROM_S = 15.0;
   static final double HAZE_FULL_S = 150.0;
   static final long HAZE_MIN_TICKS = 6000L;
   static final long HAZE_FADE_TICKS = 1200L;
   static final long DAY = 24000L;
   static final long SKIP_TICKS = 100L;
   static final long SET_TICKS = 1200L;
   static final double DRIFT = 0.5;
   static final double PLUME_MAX = 2.0;
   static final double HAZE_TOP_M = 260.0;
   static final double ASH_FULL = 5.0E-4;
   static final double SPRAY_VISIBILITY_M = 60.0;
   static final double SPRAY_S = 30.0;
   static final double SPRAY_SINK = 0.6;
   static final double SURGE_VISIBILITY_M = 50.0;
   static final double SIGMA_DENSE = 0.0978;
   static final double SIGMA_HAZE = 0.004346666666666666;
   static final double SIGMA_SPRAY = 0.0652;
   static final double SIGMA_SURGE = 0.07824;
   private final Detonation d;
   private final double reach;
   private final double fireReach;
   private final DustModel.Column[] columns = new DustModel.Column[128];
   private final double[] arrival = new double[128];
   private final double[] destroyed = new double[128];
   private final double[] ceiling = new double[128];
   private final double[] fire = new double[128];
   private final double[] spray = new double[128];
   private final double[] sprayFrom = new double[128];
   private double under;
   private double wet;
   private final double dustEnd;
   private final long hazeEnd;
   private double end;
   private final long burstGame;
   private final long burstDay;
   private long lastGame;
   private long lastDay;
   private boolean watched;
   static final double MIN_TOP_BLOCKS = 6.0;
   public static final int ROWS = 3;
   static final int DUST_ROW = 0;
   static final int SPRAY_ROW = 1;
   static final int HAZE_ROW = 2;
   private final double[] footScratch = new double[8];
   private static final int LAYERS = 8;

   public PallField(Detonation var1, long var2) {
      this.d = var1;
      this.hazeEnd = hazeEndTicks(var2);
      this.end = this.hazeEnd;
      this.burstGame = var1.gameTime();
      this.burstDay = var2;
      this.lastGame = this.burstGame;
      this.lastDay = this.burstDay;
      double var4 = Math.max(0.0, var1.hobMetres());
      double var6 = var1.yieldKt();
      DustModel.Surface var8 = DustModel.Surface.REFERENCE;
      double var9 = DustModel.reach(var4, var6, var1.surface(), var1.visibility(), var8, 0.05);
      double var11 = !var1.fires() ? 0.0 : groundRange(ThermalModel.rangeForFluence(5.0, var6, var1.surface(), var1.visibility()), var4);
      this.fireReach = var1.blocks(var11);
      this.reach = Math.max(1.0, var1.blocks(Math.max(var9, var11)) * 1.02);
      double var13 = 0.0;

      for (int var15 = 0; var15 < 128; var15++) {
         double var16 = var1.metres(this.radius(var15));
         double var18 = Math.hypot(var16, var4);
         this.arrival[var15] = var1.arrivalTicks(var1.blocks(var18));
         double var20 = var1.groundWind(this.radius(var15));
         this.destroyed[var15] = DustModel.destroyed(BlastModel.psi(var1.groundOverpressureKpa(this.radius(var15))));
         this.spray[var15] = WaterModel.spray(var20);
         this.sprayFrom[var15] = Math.max(1.0, var1.blocks(WaterModel.sprayHeight(var20)));
         this.columns[var15] = DustModel.column(var16, var4, var6, var1.surface(), var1.visibility(), var8);
         this.ceiling[var15] = Math.max(6.0, var1.blocks(this.columns[var15].ceiling()));
         this.fire[var15] = var11 <= 0.0 ? 0.0 : 1.0 - smooth(var11 * 0.85, var11 * 1.05, var16);
         var13 = Math.max(var13, this.arrival[var15] + 20.0F * var1.scale() * settledBy(this.columns[var15]));
      }

      this.dustEnd = var13;
   }

   private static double groundRange(double var0, double var2) {
      return Math.sqrt(Math.max(0.0, var0 * var0 - var2 * var2));
   }

   private static double settledBy(DustModel.Column var0) {
      double var1 = var0.positive();
      if (var0.depth(var1) < 0.05) {
         return var1;
      } else {
         double var3 = var1;
         double var5 = 21600.0;
         if (var0.depth(var5) >= 0.05) {
            return var5;
         } else {
            while (var5 - var3 > 1.0) {
               double var7 = 0.5 * (var3 + var5);
               if (var0.depth(var7) >= 0.05) {
                  var3 = var7;
               } else {
                  var5 = var7;
               }
            }

            return var5;
         }
      }
   }

   public Detonation detonation() {
      return this.d;
   }

   public double reach() {
      return this.reach;
   }

   double fireReach() {
      return this.fireReach;
   }

   double end() {
      return this.end;
   }

   double hazeTop() {
      return this.d.blocks(260.0 * Math.cbrt(this.d.yieldKt() / 15.0));
   }

   void water(double var1, double var3) {
      this.under = var1;
      this.wet = var3;
   }

   double under() {
      return this.under;
   }

   double radius(int var1) {
      return (var1 + 0.5) / 128.0 * this.reach;
   }

   DustModel.Column layer(int var1) {
      return this.columns[var1];
   }

   public void daylight(double var1, long var3, long var5) {
      long var7 = var5 - var3 - (this.lastDay - this.lastGame);
      if (var7 > 100L || var7 < -1200L && var5 - this.lastDay < -1200L) {
         boolean var9 = day(var5) && (!day(this.lastDay) || Math.floorDiv(var5, 24000L) > Math.floorDiv(this.lastDay, 24000L));
         double var10 = var9 ? var1 : Math.max(var1 + Math.floorMod(-var5, 24000L), 6000.0);
         if (var10 < this.end) {
            this.end = Math.min(this.end, this.watched ? Math.max(var10, var1 + 1200.0) : var10);
         }
      }

      this.lastGame = var3;
      this.lastDay = var5;
      this.watched = true;
   }

   private static boolean day(long var0) {
      return Math.floorMod(var0, 24000L) < 12000L;
   }

   public void rewound() {
      this.end = this.hazeEnd;
      this.lastGame = this.burstGame;
      this.lastDay = this.burstDay;
      this.watched = false;
   }

   static double profile(double var0) {
      return var0 <= 0.0 ? smooth(-1.0, -0.4, var0) : (1.0 - smooth(0.45, 1.0, var0)) * (0.55 + 0.45 * Math.exp(-2.5 * var0));
   }

   static double column(double var0) {
      double var2 = Math.min(1.0, Math.max(0.0, var0));
      double var4 = 0.548 * Math.pow(1.0 - var2, 2.45) * (1.0 + 0.83 * var2);
      if (var0 >= 0.0) {
         return var4;
      } else {
         double var6 = Math.max(0.0, Math.min(1.0, (-var0 - 0.4) / 0.6));
         return var4 + Math.min(-var0, 0.4) + 0.6 * (var6 - var6 * var6 * var6 + 0.5 * var6 * var6 * var6 * var6);
      }
   }

   static double sprayEnvelope(double var0) {
      if (var0 <= 0.5) {
         return 0.0;
      } else {
         double var2 = smooth(0.5, 3.0, var0) * Math.exp(-var0 / 30.0);
         return var2 < 0.0015 ? 0.0 : var2;
      }
   }

   static double sprayTop(double var0, double var2) {
      return var0 * (0.6 + 0.4 * Math.exp(-Math.max(var2, 0.0) / 30.0));
   }

   static double surgeProfile(double var0) {
      return (0.35 + 0.65 * smooth(0.2, 0.85, var0)) * (1.0 - smooth(0.9, 1.05, var0));
   }

   static double surgeTop(double var0) {
      return 0.55 + 0.45 * smooth(0.3, 0.95, var0);
   }

   double hazeEnvelope(double var1, double var3) {
      return var1 <= 15.0 ? 0.0 : smooth(15.0, 150.0, var1) * (1.0 - smooth(this.end - 1200.0, this.end, var3));
   }

   static long hazeEndTicks(long var0) {
      long var2 = Math.floorMod(-var0, 24000L);

      while (var2 < 6000L) {
         var2 += 24000L;
      }

      return var2;
   }

   private double perBlock(double var1) {
      return var1 / this.d.scale();
   }

   private double age(int var1, double var2) {
      return (var2 - this.arrival[var1]) / 20.0;
   }

   private double seconds(int var1, double var2) {
      return (var2 - this.arrival[var1]) / (20.0 * this.d.scale());
   }

   public void row(double var1, boolean var3, boolean var4, float[] var5) {
      double[] var6 = new double[4];

      for (int var7 = 0; var7 < 128; var7++) {
         this.dust(var7, var1, var6);
         if (!var3) {
            var6[0] = 0.0;
         }

         for (int var8 = 0; var8 < 4; var8++) {
            var5[4 * (0 + var7) + var8] = (float)var6[var8];
         }

         this.spray(var7, var1, var6);
         if (!var4) {
            var6[0] = 0.0;
         }

         for (int var9 = 0; var9 < 4; var9++) {
            var5[4 * (128 + var7) + var9] = (float)var6[var9];
         }

         this.haze(var7, var1, var6);
         if (!var3) {
            var6[0] = var6[2] = 0.0;
         }

         for (int var10 = 0; var10 < 4; var10++) {
            var5[4 * (256 + var7) + var10] = (float)var6[var10];
         }
      }
   }

   private double pallShare(int var1, double var2) {
      double var4 = var2 / (20.0 * this.d.scale());
      return this.d.metres(this.radius(var1)) < FireballModel.groundRadius(var4, Math.max(0.0, this.d.hobMetres()), this.d.yieldKt(), this.d.surface())
         ? 0.0
         : 1.0 - BlastWall.handoff(this.seconds(var1, var2) / this.columns[var1].positive());
   }

   void dust(int var1, double var2, double[] var4) {
      double var5 = this.seconds(var1, var2);
      double var7 = this.columns[var1].depth(var5);
      var4[1] = Math.max(this.d.blocks(this.columns[var1].height(var5)), 6.0);
      var4[0] = var7 < 0.05 ? 0.0 : var7 / (column(0.0) * var4[1]) * this.pallShare(var1, var2);
      var4[2] = this.fire[var1] * smooth(30.0, 300.0, this.age(var1, var2));
      var4[3] = mixed(var5 - this.columns[var1].positive());
   }

   static double mixed(double var0) {
      return var0 <= 0.0 ? 0.0 : 1.0 - Math.exp(-var0 / 60.0);
   }

   static double clumps(double var0, double var2) {
      return 1.0 + (var0 - 1.0) * (1.0 - 0.8 * var2);
   }

   void spray(int var1, double var2, double[] var4) {
      double var5 = this.seconds(var1, var2);
      var4[0] = this.spray[var1] <= 0.0 ? 0.0 : this.perBlock(0.0652) * this.spray[var1] * sprayEnvelope(var5) * this.pallShare(var1, var2);
      var4[1] = Math.max(sprayTop(this.sprayFrom[var1], var5), 1.0);
      var4[2] = var4[3] = 0.0;
   }

   public boolean surge(double var1, double[] var3) {
      var3[0] = var3[1] = var3[2] = 0.0;
      if (!(this.wet <= 0.0) && !(var1 <= 0.0)) {
         double var4 = var1 / (20.0F * this.d.scale());
         double var6 = this.d.yieldKt();
         double var8 = WaterModel.surgeDensity(var4, var6) * this.wet;
         double var10 = WaterModel.surgeRadius(var4, var6);
         if (!(var8 < 0.0015) && !(var10 <= 0.0)) {
            var3[0] = this.d.blocks(var10);
            var3[1] = Math.max(6.0, this.d.blocks(WaterModel.surgeHeight(var4, var6)));
            var3[2] = this.perBlock(0.07824) * var8;
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   double share(int var1, double var2) {
      return var2 <= 0.0 ? 0.0 : Math.max(0.0, Math.min(1.0, (var2 - this.arrival[var1]) / var2));
   }

   public void source(double var1, double var3, double var5, double[] var7) {
      this.drift(var5, var7);
      double var8 = this.share(this.bin(Math.hypot(var1, var3)), var5);
      var7[0] = var1 - var7[0] * var8;
      var7[1] = var3 - var7[1] * var8;
   }

   void haze(int var1, double var2, double[] var4) {
      double var5 = this.age(var1, var2);
      var4[0] = this.perBlock(0.004346666666666666) * this.fire[var1] * this.hazeEnvelope(var5, var2);
      var4[1] = Math.max(this.ceiling[var1], this.hazeTop() * (0.5 + 0.5 * smooth(15.0, 150.0, var5)));
      var4[2] = this.fire[var1] * this.fireLight(var5, var2);
      var4[3] = this.share(var1, var2);
   }

   double fireLight(double var1, double var3) {
      return var1 <= 0.0 ? 0.0 : smooth(5.0, 60.0, var1) * (1.0 - smooth(this.end - 1200.0, this.end, var3));
   }

   double fireBelow(double var1) {
      return this.fireReach > 0.0 ? this.fireLight(this.age(0, var1), var1) : 0.0;
   }

   public boolean visible(double var1) {
      return var1 > 0.0 && (var1 <= this.arrival[127] || var1 < this.dustEnd || this.surge(var1, new double[3]));
   }

   public void drift(double var1, double[] var3) {
      double var4 = this.d.blocks(this.d.windSpeed()) * 0.5 * var1 / 20.0;
      var3[0] = Math.cos(this.d.windDir()) * var4;
      var3[1] = Math.sin(this.d.windDir()) * var4;
   }

   public double extent(double var1) {
      double[] var3 = new double[3];
      boolean var4 = this.surge(var1, var3);
      return this.atSource(var1, var4, var3) + this.d.blocks(this.d.windSpeed()) * 0.5 * (var4 ? var1 : Math.min(var1, this.dustEnd)) / 20.0;
   }

   public double sourceExtent(double var1) {
      double[] var3 = new double[3];
      return this.atSource(var1, this.surge(var1, var3), var3);
   }

   private double atSource(double var1, boolean var3, double[] var4) {
      return (var3 ? Math.max(this.reach, 1.05 * var4[0]) : this.reach) + this.plume(var1);
   }

   public double plume(double var1) {
      return Math.min(2.0 * this.fireReach, this.d.blocks(this.d.windSpeed()) * var1 / 20.0);
   }

   static double plumeThin(double var0, double var2) {
      return 1.0 - 0.5 * var0 / Math.max(var2, 1.0);
   }

   static double edge(double var0) {
      return 1.0 - smooth(0.96, 1.0, var0);
   }

   public double sigma(double var1, double var3, double var5, double var7, double var9, PallField.Water var11) {
      double[] var12 = new double[8];
      this.layers(var1, var3, var9, var11, var12);
      double var13 = var5 - Math.max(var7, 0.0);
      return var12[0] * profile(var13 / var12[2])
         + var12[1] * profile(var13 / var12[7])
         + var12[3] * profile(var13 / var12[4])
         + var12[5] * profile(var13 / var12[6]);
   }

   public double mist(double var1, double var3, double var5, double var7, double var9, PallField.Water var11) {
      double[] var12 = new double[8];
      this.layers(var1, var3, var9, var11, var12);
      double var13 = var5 - Math.max(var7, 0.0);
      return var12[1] * profile(var13 / var12[7]) + var12[5] * profile(var13 / var12[6]);
   }

   public double tau(double var1, double var3, double var5, double var7, double var9, double var11, PallField.Water var13) {
      if (!(var7 > var5)) {
         return 0.0;
      } else {
         double[] var14 = new double[8];
         this.layers(var1, var3, var11, var13, var14);
         double var15 = Math.max(var9, 0.0);
         double var17 = var5 - var15;
         double var19 = var7 - var15;
         return var14[0] * between(var17, var19, var14[2])
            + var14[1] * between(var17, var19, var14[7])
            + var14[3] * between(var17, var19, var14[4])
            + var14[5] * between(var17, var19, var14[6]);
      }
   }

   public double dustTau(double var1, double var3, double var5, PallField.Water var7) {
      double[] var8 = new double[8];
      this.layers(var1, var3, var5, var7, var8);
      double var9 = Double.POSITIVE_INFINITY;
      return var8[0] * between(0.0, var9, var8[2]) + var8[1] * between(0.0, var9, var8[7]);
   }

   public void footLayer(double var1, double var3, PallField.Water var5, double[] var6) {
      double[] var7 = this.footScratch;
      double var8 = 0.0;
      double var10 = 0.0;

      for (int var12 = 0; var12 < 4; var12++) {
         this.layers(var12 == 0 ? var1 : (var12 == 1 ? -var1 : 0.0), var12 == 2 ? var1 : (var12 == 3 ? -var1 : 0.0), var3, var5, var7);
         var8 += var7[0] + var7[1];
         var10 += var7[0] * var7[2] + var7[1] * var7[7];
      }

      var6[0] = var8 / 4.0;
      var6[1] = var8 > 0.0 ? var10 / var8 : 1.0;
   }

   private static double between(double var0, double var2, double var4) {
      double var6 = Math.max(var0 / var4, -1.0);
      double var8 = Math.min(var2 / var4, 1.0);
      return var4 * (simpson(var6, Math.min(var8, 0.0)) + simpson(Math.max(var6, 0.0), var8));
   }

   private static double simpson(double var0, double var2) {
      if (!(var2 > var0)) {
         return 0.0;
      } else {
         byte var4 = 32;
         double var5 = (var2 - var0) / var4;
         double var7 = profile(var0) + profile(var2);

         for (int var9 = 1; var9 < var4; var9++) {
            var7 += (var9 % 2 == 1 ? 4 : 2) * profile(var0 + var9 * var5);
         }

         return var7 * var5 / 3.0;
      }
   }

   private void layers(double var1, double var3, double var5, PallField.Water var7, double[] var8) {
      var8[0] = var8[1] = var8[3] = var8[5] = 0.0;
      var8[2] = var8[4] = var8[6] = var8[7] = 1.0;
      double[] var9 = new double[2];
      double[] var10 = new double[4];
      this.source(var1, var3, var5, var9);
      double var11 = var9[0];
      double var13 = var9[1];
      double var15 = Math.hypot(var11, var13) / this.reach;
      if (var15 < 1.0) {
         int var17 = this.bin(var15 * this.reach);
         this.dust(var17, var5, var10);
         double var18 = var10[0];
         double var20 = var10[1];
         this.spray(var17, var5, var10);
         double var22 = edge(var15);
         double var24 = var18 + var10[0] > 0.0 ? var7.at(var11, var13) : 0.0;
         var8[0] = var18 * (1.0 - var24) * var22;
         var8[1] = var10[0] * var24 * var22;
         var8[2] = Math.max(var20, 1.0);
         var8[7] = Math.max(var10[1], 1.0);
      }

      double var34 = this.plume(var5);
      double var19 = Math.cos(this.d.windDir());
      double var21 = Math.sin(this.d.windDir());
      double var23 = Math.max(0.0, Math.min(var34, var1 * var19 + var3 * var21));
      double var25 = var1 - var19 * var23;
      double var27 = var3 - var21 * var23;
      double var29 = Math.hypot(var25, var27) / this.reach;
      if (var29 < 1.0) {
         this.haze(this.bin(var29 * this.reach), var5, var10);
         if (var10[0] > 0.0) {
            var8[3] = var10[0] * (1.0 - var7.at(var25, var27)) * plumeThin(var23, var34) * edge(var29);
            var8[4] = Math.max(var10[1], 1.0);
         }
      }

      double[] var31 = new double[3];
      if (this.surge(var5, var31)) {
         this.drift(var5, var9);
         double var32 = Math.hypot(var1 - var9[0], var3 - var9[1]) / var31[0];
         var8[5] = var31[2] * surgeProfile(var32);
         var8[6] = Math.max(var31[1] * surgeTop(var32), 1.0);
      }
   }

   public double ashRate(double var1, double var3, double var5, PallField.Water var7) {
      double[] var8 = new double[2];
      this.source(var1, var3, var5, var8);
      double var9 = 0.0;
      double var11 = var8[0];
      double var13 = var8[1];
      double var15 = Math.hypot(var11, var13) / this.reach;
      if (var15 < 1.0) {
         int var17 = this.bin(var15 * this.reach);
         double var18 = this.seconds(var17, var5);
         if (this.columns[var17].depth(var18) >= 0.05) {
            var9 = Math.min(1.0, this.columns[var17].fallout(var18) / 5.0E-4) * smooth(15.0, 60.0, this.age(var17, var5)) * edge(var15);
            if (var9 > 0.0) {
               var9 *= 1.0 - var7.at(var11, var13);
            }
         }
      }

      double var34 = this.plume(var5);
      double var19 = Math.cos(this.d.windDir());
      double var21 = Math.sin(this.d.windDir());
      double var23 = Math.max(0.0, Math.min(var34, var1 * var19 + var3 * var21));
      double var25 = var1 - var19 * var23;
      double var27 = var3 - var21 * var23;
      double var29 = Math.hypot(var25, var27) / this.reach;
      if (var29 < 1.0) {
         int var31 = this.bin(var29 * this.reach);
         double var32 = 0.8 * this.fire[var31] * this.hazeEnvelope(this.age(var31, var5), var5) * plumeThin(var23, var34) * edge(var29);
         if (var32 > var9) {
            var9 = Math.max(var9, var32 * (1.0 - var7.at(var25, var27)));
         }
      }

      return Math.min(1.0, var9);
   }

   public double paperRate(double var1, double var3, double var5, PallField.Water var7) {
      double var8 = Math.hypot(var1, var3);
      if (var8 >= this.reach) {
         return 0.0;
      } else {
         int var10 = this.bin(var8);
         double var11 = this.age(var10, var5);
         double var13 = smooth(0.3, 0.7, this.destroyed[var10]) * smooth(5.0, 20.0, var11) * (1.0 - smooth(120.0, 300.0, var11));
         return var13 <= 0.0 ? 0.0 : var13 * (1.0 - var7.at(var1, var3));
      }
   }

   private int bin(double var1) {
      return Math.min(127, Math.max(0, (int)(var1 / this.reach * 128.0)));
   }

   static double smooth(double var0, double var2, double var4) {
      double var6 = Math.max(0.0, Math.min(1.0, (var4 - var0) / (var2 - var0)));
      return var6 * var6 * (3.0 - 2.0 * var6);
   }

   @FunctionalInterface
   public interface Water {
      PallField.Water DRY = (var0, var2) -> 0.0;

      double at(double var1, double var3);
   }
}
