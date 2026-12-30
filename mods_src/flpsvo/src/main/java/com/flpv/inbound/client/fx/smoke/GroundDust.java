package com.flpv.inbound.client.fx.smoke;

import com.flpv.inbound.nuclear.model.DustModel;
import com.flpv.inbound.nuclear.model.HobBlast;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.util.Mth;

public final class GroundDust {
   public static final int SECTORS = 8;
   public static final double[] BANDS = new double[]{3.0, 6.0, 12.0, 24.0, 48.0};
   static final int RINGS = 24;
   static final int ANNULI = BANDS.length;
   static final int STEPS = 112;
   static final double T0 = 0.01;
   static final double GROW = 1.12;
   static final double INNER = 0.1;
   static final double OUTER_PSI = 0.3;
   static final double FR = 1.19;
   static final double DROP = 1.0;
   final CloudModel.Air air;
   final double yieldKt;
   final double hob;
   private final double groundWind;
   private double nodeT = Double.NaN;
   private double nodeAt;
   private final double[] r;
   private final double[] area;
   private final double[][] arrival;
   private final double[][] positive;
   private final double[][] mass;
   private final double[][] first;
   private final double[][] stem;
   private final double[][] stemFrom;
   private final boolean[][] ball;
   private final double[][] surface;
   private final GroundDust.Relief relief;
   private final boolean skirt;
   private final double skirtR;
   private final int[] annulus;
   private final double[][] heading = new double[8][ANNULI];
   private final double[][] openArc = new double[8][ANNULI];
   private final double[] reach = new double[8];
   private boolean walled;
   private double wallFrom;
   private double wallTop;
   private final List<double[]>[][] chain = new List[8][ANNULI];
   private final double[][] sv = new double[ANNULI][112];
   private final double[][] settled = new double[ANNULI][112];
   private final double[] stemTime = new double[112];
   private final double[] drawn = new double[112];
   private final double[] slump = new double[112];
   final double slumpFrom;
   public final double total;
   public final double stemReach;
   public final double life;
   public final double drawnFrom;
   private double boundInitialV;
   private final double[] boundRadius = new double[112];
   private final double[] boundWidth = new double[112];
   private final double[] windForward = new double[112];
   private final double[] windBackward = new double[112];
   static final double SKIRT_S = 0.5;
   static final double SKIRT_R0 = 2.0;
   static final double WALL = 2.0;
   static final int ARC = 9;
   static final double CHAIN_STEP = 1.5;
   static final double OUT_STEP = 0.25;
   static final double OUT_MAX = 1.5;
   private final HashMap<Long, Double> axes = new HashMap<>();
   static final int AXIS_CELL = 2;
   static final int AXIS_RUN = 8;
   static final double REACH_MAX = 3.0;
   private static final Map<String, GroundDust.Rings> CACHE = new LinkedHashMap<String, GroundDust.Rings>(64, 0.75F, true) {
      @Override
      public boolean removeEldestEntry(Entry<String, GroundDust.Rings> var1) {
         return this.size() > 256;
      }
   };
   static final double EDGE_SIGMAS = 4.0;
   private int preparedNode = -1;
   private static final GroundDust.Probe DISCARD = (var0x, var2, var4, var6, var8, var10, var12, var14) -> {};
   static final double[] PATH;
   private final GroundDust.Path[][] paths = new GroundDust.Path[ANNULI][8];
   static final int PROBES = 16;
   static final int PATH_FROM = 2;
   static final double[][] FOOTPRINT;
   static final double LEE = 0.5;

   static int band(double var0) {
      int var2 = 0;
      double var3 = Double.MAX_VALUE;
      double var5 = Math.log(Math.max(var0, 0.001));

      for (int var7 = 0; var7 < BANDS.length; var7++) {
         double var8 = Math.abs(Math.log(BANDS[var7]) - var5);
         if (var8 < var3) {
            var3 = var8;
            var2 = var7;
         }
      }

      return var2;
   }

   GroundDust(double var1, double var3, double var5, CloudModel.Air var7) {
      this(var1, var3, var5, GroundDust.Ground.BARE, var7);
   }

   GroundDust(double var1, double var3, double var5, GroundDust.Ground var7, CloudModel.Air var8) {
      this(var1, var3, var5, var7, var8, 0.0);
   }

   static GroundDust skirt(double var0, double var2, double var4, GroundDust.Ground var6, CloudModel.Air var7) {
      GroundDust.Ground var8 = new GroundDust.Ground(var6.loose(), var6.covered(), var6.hard(), GroundDust.Ground.filled(-Math.max(0.0, var2)), var6.relief());
      return new GroundDust(var4 > 0.0 ? var0 : 0.0, var2, 0.0, var8, var7, var4);
   }

   private GroundDust(double var1, double var3, double var5, GroundDust.Ground var7, CloudModel.Air var8, double var9) {
      this.air = var8;
      this.groundWind = Math.sqrt(var8.windX() * var8.windX() + var8.windZ() * var8.windZ()) * var8.wind(2.0);
      this.yieldKt = CloudModel.equivalentKt(var1);
      this.hob = Math.max(0.0, var3);
      this.relief = var7.relief();
      this.skirt = var9 > 0.0;
      this.surface = new double[8][BANDS.length];
      double[][] var11 = new double[8][BANDS.length];
      double var12 = 0.0;

      for (int var14 = 0; var14 < 8; var14++) {
         for (int var15 = 0; var15 < BANDS.length; var15++) {
            double var16 = var7.height()[var14][var15];
            this.surface[var14][var15] = Double.isNaN(var16) ? -this.hob : var16;
            var11[var14][var15] = rounded(Math.abs(this.surface[var14][var15]));
            if (var1 > 0.0) {
               var12 = Math.max(var12, HobBlast.rangeFor(0.3, var11[var14][var15], this.yieldKt));
            }
         }
      }

      double[] var40 = new double[24];
      double[] var41 = new double[24];
      double var42 = 2.0 * Math.cbrt(Math.max(var1, 0.0));
      double var18 = var9 > 0.0 ? 2.0 * var42 : 0.0;
      this.skirtR = var18;
      if (var12 > 0.1) {
         for (int var20 = 0; var20 < 24; var20++) {
            double var21 = var20 == 0 ? 0.0 : 0.1 * Math.pow(var12 / 0.1, var20 / 24.0);
            double var23 = 0.1 * Math.pow(var12 / 0.1, (var20 + 1.0) / 24.0);
            var40[var20] = var20 == 0 ? 0.5 * var23 : Math.sqrt(var21 * var23);
            double var25 = Math.min(var23, var18);
            if (var21 < var18) {
               var40[var20] = 0.6666666666666666 * (var25 * var25 * var25 - var21 * var21 * var21) / (var25 * var25 - var21 * var21);
            }

            var41[var20] = Math.PI * (var23 * var23 - var21 * var21);
         }
      }

      this.r = var40;
      this.area = var41;
      this.arrival = new double[8][24];
      this.positive = new double[8][24];
      this.mass = new double[8][24];
      this.first = new double[8][24];
      this.stem = new double[8][24];
      this.stemFrom = new double[8][24];
      this.ball = new boolean[8][24];
      double var43 = DustModel.Surface.HARD.supply();

      for (int var22 = 0; var22 < 8 && var12 > 0.1; var22++) {
         for (int var46 = 0; var46 < 24; var46++) {
            int var24 = band(this.r[var46]);
            GroundDust.Rings var50 = rings(var1, var11[var22][var24], var5, DustModel.Surface.FIELD, var12);
            GroundDust.Rings var26 = rings(var1, var11[var22][var24], var5, DustModel.Surface.COVERED, var12);
            double var27 = Math.min(var43 * this.area[var46], var50.mass[var46]);
            double var29 = Math.min(var43 * this.area[var46], var26.mass[var46]);
            this.mass[var22][var46] = (
                  var7.loose()[var22][var24] * var50.mass[var46] + var7.covered()[var22][var24] * var29 + var7.hard()[var22][var24] * var27
               )
               / 8.0;
            this.arrival[var22][var46] = var50.arrival[var46];
            this.positive[var22][var46] = var50.positive[var46];
            this.first[var22][var46] = var50.first[var46];
            this.stem[var22][var46] = var50.stem[var46];
            this.stemFrom[var22][var46] = var50.stemFrom[var46];
            this.ball[var22][var46] = var50.ball[var46];
            if (var9 > 0.0) {
               double var31 = var46 == 0 ? 0.0 : 0.1 * Math.pow(var12 / 0.1, var46 / 24.0);
               double var33 = 0.1 * Math.pow(var12 / 0.1, (var46 + 1.0) / 24.0);
               double var35 = Math.max(0.0, Math.min(var33, var18) * Math.min(var33, var18) - Math.min(var31, var18) * Math.min(var31, var18));
               this.mass[var22][var46] = var18 > 0.0 ? var9 * var35 / (var18 * var18) / 8.0 : 0.0;
               this.arrival[var22][var46] = 0.5 * var31 / Math.max(var18, 1.0E-9);
               this.positive[var22][var46] = Math.max(0.5 * (Math.min(var33, var18) - Math.min(var31, var18)) / Math.max(var18, 1.0E-9), 0.05);
               this.first[var22][var46] = var42;
               this.stem[var22][var46] = 0.0;
               this.ball[var22][var46] = false;
            }
         }
      }

      for (int var44 = 0; var44 < 8; var44++) {
         Arrays.fill(this.heading[var44], (Math.PI * 2) * (var44 + 0.5) / 8.0);
         Arrays.fill(this.openArc[var44], 1.0);
         this.reach[var44] = 1.0;
      }

      if (var9 > 0.0 && var12 > 0.1) {
         this.channel(-this.hob);
      }

      double var45 = 0.0;

      for (int var47 = 0; var47 < 8; var47++) {
         for (int var51 = 0; var51 < 24; var51++) {
            if (!this.ball[var47][var51]) {
               var45 += this.mass[var47][var51];
            }
         }
      }

      this.total = var45;
      this.stemReach = 1000.0 * Math.cbrt(this.yieldKt / 15.0);
      this.annulus = new int[24];

      for (int var48 = 0; var48 < 24; var48++) {
         this.annulus[var48] = band(this.r[var48]);
      }

      double[] var49 = new double[ANNULI];
      double[] var52 = new double[ANNULI];
      double var53 = Double.MAX_VALUE;
      double var28 = 0.0;

      for (int var30 = 0; var30 < 8; var30++) {
         var53 = Math.min(var53, this.stemFrom[var30][0]);

         for (int var59 = 0; var59 < 24; var59++) {
            if (!this.ball[var30][var59]) {
               var49[this.annulus[var59]] = var49[this.annulus[var59]] + this.mass[var30][var59] * this.first[var30][var59];
               var52[this.annulus[var59]] = var52[this.annulus[var59]] + this.mass[var30][var59];
               var28 += this.mass[var30][var59] * this.r[var59] * this.r[var59];
            }
         }
      }

      for (int var54 = 0; var54 < ANNULI; var54++) {
         var49[var54] = var52[var54] > 0.0 ? var49[var54] / var52[var54] : 0.1;
      }

      this.slumpFrom = var45 > 0.0 ? Math.max(var28 / var45, 1.0) : 1.0;

      for (int var55 = 1; var55 < 112; var55++) {
         double var60 = time(var55 - 1);
         double var63 = time(var55);
         double var65 = var63 - var60;
         double var37 = 0.5 * (var60 + var63);

         for (int var39 = 0; var39 < ANNULI; var39++) {
            this.sv[var39][var55] = this.sigmaV(var49[var39], var63);
            this.settled[var39][var55] = this.settled[var39][var55 - 1] + var65 / (1.25 * this.sigmaV(var49[var39], var37));
         }

         this.stemTime[var55] = this.stemTime[var55 - 1] + (var37 > var53 ? var65 * this.under(var37) : 0.0);
      }

      for (int var56 = 0; var56 < ANNULI; var56++) {
         this.sv[var56][0] = this.sigmaV(var49[var56], 0.0);
      }

      for (int var57 = 1; var57 < 112; var57++) {
         double var61 = 0.5 * (time(var57 - 1) + time(var57));
         double var64 = 0.0;
         double var66 = 0.0;

         for (int var67 = 0; var67 < 8; var67++) {
            for (int var38 = 0; var38 < 24; var38++) {
               if (!this.ball[var67][var38] && !(var61 <= this.arrival[var67][var38])) {
                  if (var61 > this.stemFrom[var67][var38]) {
                     var64 += this.stem[var67][var38] / 90.0 * this.under(var61) * this.ringNow(var67, var38, var61);
                  }

                  var66 += this.massNow(var67, var38, var61);
               }
            }
         }

         double var68 = time(var57) - time(var57 - 1);
         this.drawn[var57] = this.drawn[var57 - 1] + var64 * var68;
         this.slump[var57] = this.slump[var57 - 1] + 2.38 * Math.sqrt(9.80665 * var66 / 3.848451000647497) * var68;
      }

      int var58 = 1;

      while (var58 < 112 && this.drawn[var58] <= 0.0) {
         var58++;
      }

      this.drawnFrom = var58 < 112 ? time(var58 - 1) : Double.POSITIVE_INFINITY;
      this.life = this.lifeSeconds();

      for (int var62 = 0; var62 < 8; var62++) {
         for (int var32 = 0; var32 < 24; var32++) {
            if (!this.ball[var62][var32] && this.mass[var62][var32] > 0.0) {
               this.boundInitialV = Math.max(this.boundInitialV, this.first[var62][var32] / 2.5);
            }
         }
      }

      this.support();
   }

   private void support() {
      double[] var1 = new double[24];

      for (int var2 = 0; var2 < 112; var2++) {
         double var3 = time(var2);
         double var5 = var2 + 1 < 112 ? time(var2 + 1) : Math.max(var3, 3600.0);
         double var7 = this.at(this.stemTime, var3);
         double var9 = this.at(this.stemTime, var5);
         this.boundWidth[var2] = -1.0;

         for (int var11 = 0; var11 < 8; var11++) {
            for (int var12 = 0; var12 < ANNULI; var12++) {
               double var13 = 0.0;
               double var15 = 0.0;
               double var17 = 0.0;
               double var19 = Double.POSITIVE_INFINITY;
               double var21 = 0.0;

               for (int var23 = 0; var23 < 24; var23++) {
                  var1[var23] = 0.0;
                  if (this.annulus[var23] == var12 && !this.ball[var11][var23] && !(this.mass[var11][var23] <= 0.0)) {
                     double var24 = this.mass[var11][var23];
                     var13 += var24 * this.liftedShare(var11, var23, var3) * Math.exp(-this.stem[var11][var23] * var9 / 90.0);
                     double var26 = var24 * this.liftedShare(var11, var23, var5) * Math.exp(-this.stem[var11][var23] * var7 / 90.0);
                     if (!(var26 <= 0.0)) {
                        var1[var23] = var26;
                        var15 += var26;
                        var17 += var26 * this.r[var23];
                        var19 = Math.min(var19, this.r[var23]);
                        var21 = Math.max(var21, this.r[var23]);
                     }
                  }
               }

               if (!(var15 * DustModel.extinctionAloft(this.at(this.settled[var12], var3)) <= 1.0E-9)) {
                  double var39 = var13 > 0.0 ? Math.min(var21, var17 / var13) : var21;
                  double var25 = var17 / var15;
                  double var27 = 0.0;

                  for (int var29 = 0; var29 < 24; var29++) {
                     var27 += var1[var29] * (this.r[var29] - var25) * (this.r[var29] - var25);
                  }

                  double var41 = 0.25 * (var21 - var19) * (var21 - var19);
                  var27 = var13 > 0.0 ? Math.min(var41, var27 / var13) : var41;
                  double var31 = Math.max(Math.sqrt(var27) * this.reach[var11], Math.PI * var39 / 8.0 / 1.25 * this.openArc[var11][var12]);
                  this.boundRadius[var2] = Math.max(this.boundRadius[var2], var39 * this.reach[var11]);
                  this.boundWidth[var2] = Math.max(this.boundWidth[var2], var31);
               }
            }
         }

         if (var2 > 0) {
            this.boundRadius[var2] = Math.max(this.boundRadius[var2], this.boundRadius[var2 - 1]);
         }
      }

      for (int var33 = 0; var33 < ANNULI; var33++) {
         int var34 = 1;
         double var4 = 0.0;
         double var6 = 0.0;
         double var8 = 0.0;

         for (int var10 = 0; var10 < 112; var10++) {
            double var36 = var10 + 1 < 112 ? time(var10 + 1) : 3600.0;

            while (var34 < PATH.length && PATH[var34 - 1] <= var36) {
               double var37 = PATH[var34++];
               double var35 = this.air.wind(Math.max(2.0, 0.8 * this.at(this.sv[var33], var37))) * var37;
               double var38 = var35 - var4;
               var6 += Math.max(0.0, var38);
               var8 += Math.max(0.0, -var38);
               var4 = var35;
            }

            this.windForward[var10] = Math.max(this.windForward[var10], var6);
            this.windBackward[var10] = Math.max(this.windBackward[var10], var8);
         }
      }
   }

   double ring(int var1) {
      return this.r[var1];
   }

   double mass(int var1, int var2) {
      return this.mass[var1][var2];
   }

   private double floor(double var1) {
      if (this.skirtR <= 0.0) {
         return var1;
      } else {
         double[] var3 = new double[288];
         int var4 = 0;

         for (int var5 = 0; var5 < 4; var5++) {
            double var6 = this.skirtR * (1.0 + var5 / 3.0);

            for (int var8 = 0; var8 < 72; var8++) {
               double var9 = (Math.PI * 2) * (var8 + 0.5) / 72.0;
               double var11 = this.relief.at(var6 * Math.cos(var9), var6 * Math.sin(var9));
               if (!Double.isNaN(var11)) {
                  var3[var4++] = var11;
               }
            }
         }

         if (var4 == 0) {
            return var1;
         } else {
            Arrays.sort(var3, 0, var4);
            return Math.max(var1, var3[var4 / 4]);
         }
      }
   }

   private void channel(double var1) {
      var1 = this.floor(var1);
      double[][] var3 = new double[8][24];
      double[][] var4 = new double[8][24];

      for (int var5 = 0; var5 < 24; var5++) {
         double var6 = 0.0;
         double var8 = 0.0;

         for (int var10 = 0; var10 < 8; var10++) {
            var6 += this.mass[var10][var5];
            int var11 = 0;
            double var12 = 0.0;

            for (int var14 = 0; var14 < 9; var14++) {
               double var15 = (Math.PI * 2) * (var10 + (var14 + 0.5) / 9.0) / 8.0;
               double var17 = this.relief.at(this.r[var5] * Math.cos(var15), this.r[var5] * Math.sin(var15));
               if (!(var17 > var1 + 2.0)) {
                  var11++;
                  var12 += var15;
               }
            }

            var3[var10][var5] = var11 / 9.0;
            var4[var10][var5] = var11 != 9 && var11 != 0 ? var12 / var11 : (Math.PI * 2) * (var10 + 0.5) / 8.0;
            var8 += var3[var10][var5];
         }

         if (!(var8 <= 0.0) && !(var8 >= 8.0) && !(var6 <= 0.0)) {
            for (int var35 = 0; var35 < 8; var35++) {
               this.mass[var35][var5] = var6 * var3[var35][var5] / var8;
            }

            this.walled = true;
         } else {
            for (int var34 = 0; var34 < 8; var34++) {
               var3[var34][var5] = 1.0;
               var4[var34][var5] = (Math.PI * 2) * (var34 + 0.5) / 8.0;
            }
         }
      }

      if (this.walled) {
         this.wallFrom = var1 + 2.0;
         double var27 = 0.0;
         int var7 = 0;

         for (int var28 = 0; var28 < 24; var28++) {
            for (int var9 = 0; var9 < 8; var9++) {
               for (int var36 = 0; var36 < 9; var36++) {
                  double var40 = (Math.PI * 2) * (var9 + (var36 + 0.5) / 9.0) / 8.0;
                  double var13 = this.relief.at(this.r[var28] * Math.cos(var40), this.r[var28] * Math.sin(var40));
                  if (var13 > this.wallFrom) {
                     var27 += var13 - var1;
                     var7++;
                  }
               }
            }
         }

         this.wallTop = var7 > 0 ? var27 / var7 : 0.0;

         for (List[] var41 : this.chain) {
            Arrays.fill(var41, null);
         }

         this.axes.clear();

         for (int var30 = 0; var30 < 8; var30++) {
            double[] var33 = new double[ANNULI];
            double[] var38 = new double[ANNULI];
            double[] var42 = new double[ANNULI];

            for (int var46 = 0; var46 < 24; var46++) {
               int var51 = band(this.r[var46]);
               var33[var51] += this.mass[var30][var46];
               var38[var51] += this.mass[var30][var46] * var4[var30][var46];
               var42[var51] += this.mass[var30][var46] * var3[var30][var46];
            }

            for (int var47 = 0; var47 < ANNULI; var47++) {
               if (!(var33[var47] <= 0.0)) {
                  this.heading[var30][var47] = var38[var47] / var33[var47];
                  this.openArc[var30][var47] = var42[var47] / var33[var47];
               }
            }
         }

         double var31 = 0.0;
         double[] var39 = new double[8];

         for (int var43 = 0; var43 < 8; var43++) {
            for (int var48 = 0; var48 < 24; var48++) {
               var39[var43] += this.mass[var43][var48];
            }
         }

         for (double var53 : var39) {
            var31 += var53;
         }

         if (!(var31 <= 0.0) && !(this.skirtR <= 0.0)) {
            for (int var45 = 0; var45 < 8; var45++) {
               double var50 = var39[var45] / var31 * Math.PI * this.skirtR * this.skirtR;
               double var54 = 0.0;
               double var16 = 0.0;
               double var18 = Math.max(0.5, this.skirtR / 40.0);

               while (var54 < var50 && var16 < 3.0 * this.skirtR) {
                  double var20 = var16 + var18 / 2.0;
                  int var22 = 0;

                  for (int var23 = 0; var23 < 9; var23++) {
                     double var24 = (Math.PI * 2) * (var45 + (var23 + 0.5) / 9.0) / 8.0;
                     if (!(this.relief.at(var20 * Math.cos(var24), var20 * Math.sin(var24)) > var1 + 2.0)) {
                        var22++;
                     }
                  }

                  double var55 = (Math.PI / 4) * var20 * var18 * var22 / 9.0;
                  if (var54 + var55 >= var50 && var55 > 0.0) {
                     var16 += var18 * (var50 - var54) / var55;
                     var54 = var50;
                  } else {
                     var54 += var55;
                     var16 += var18;
                  }
               }

               this.reach[var45] = Math.max(1.0, Math.min(3.0, var16 / this.skirtR));
            }
         }
      }
   }

   private double[] open(int var1, int var2, double var3) {
      int var5 = (int)Math.round(2.0 * var3);
      List<double[]> var6 = this.chain[var1][var2];
      if (var6 == null) {
         var6 = this.chain[var1][var2] = new ArrayList<>();
         var6.add(new double[]{this.heading[var1][var2], 0.0, 1.0});
      }

      double var7 = (Math.PI * 2) * var1 / 8.0;

      while (var6.size() <= var5) {
         SmokePreparation.checkpoint();
         double[] var9 = (double[])var6.get(var6.size() - 1);
         double var10 = 0.5 * var6.size();
         double var12 = Double.MAX_VALUE;
         double[] var14 = new double[]{var9[0], var9[1], 0.0};

         for (int var15 = 0; var15 < 18; var15++) {
            double var16 = var7 + (Math.PI / 4) * (var15 + 0.5) / 18.0;
            double var18 = var10 * Math.cos(var16);
            double var20 = var10 * Math.sin(var16);
            double var22 = Math.hypot(var18 - var9[1] * Math.cos(var9[0]), var20 - var9[1] * Math.sin(var9[0]));
            if (!(var22 > 1.5) && !(this.relief.at(var18, var20) > this.wallFrom) && Math.abs(var16 - var9[0]) < var12) {
               var12 = Math.abs(var16 - var9[0]);
               var14 = new double[]{var16, var10, 1.0};
            }
         }

         var6.add(var14);
      }

      double[] var24 = (double[])var6.get(var5);
      return new double[]{var24[0], var24[2] > 0.0 ? var3 : var24[1]};
   }

   private static double off(int var0, double var1) {
      return Math.abs(Math.IEEEremainder(var1 - Math.PI * var0 / 8.0, Math.PI));
   }

   private double[] canyon(int var1, double var2, double var4, double var6, double var8, double var10, double var12) {
      double var14 = 0.8 * this.at(this.sv[var1], var2);
      double var16 = this.wallTop > 0.0 ? Mth.clamp(2.0 - 2.0 * var14 / this.wallTop, 0.0, 1.0) : 0.0;
      double var18 = 0.0;
      double var20 = 0.0;
      if (var16 > 0.0) {
         double var22 = this.axis(var4, var6, Math.atan2(var10, var8));
         if (!Double.isNaN(var22)) {
            double var24 = Math.cos(var22);
            double var26 = Math.sin(var22);
            double var28 = var8 * var24 + var10 * var26;
            var18 = var16 * (var8 - var28 * var24);
            var20 = var16 * (var10 - var28 * var26);
         }
      }

      return this.relief.at(var4 + var8 - var18, var6 + var10 - var20) > Math.max(this.wallFrom, var12 + var14)
         ? new double[]{var8, var10}
         : new double[]{var18, var20};
   }

   private double[] out(double var1, double var3, double var5) {
      double var7 = Math.max(this.wallFrom, var5);
      if (!(this.relief.at(var1, var3) > var7)) {
         return new double[]{var1, var3};
      } else {
         for (double var9 = 0.25; var9 <= 1.500000001; var9 += 0.25) {
            for (int var11 = 0; var11 < 16; var11++) {
               double var12 = Math.PI * var11 / 8.0;
               double var14 = var1 + var9 * Math.cos(var12);
               double var16 = var3 + var9 * Math.sin(var12);
               if (!(this.relief.at(var14, var16) > var7)) {
                  return new double[]{var14, var16};
               }
            }
         }

         return new double[]{var1, var3};
      }
   }

   private double[] young(int var1, double var2, double[] var4, double var5) {
      if (!this.walled) {
         return new double[]{0.0, 0.0};
      } else {
         double[] var7 = this.drift(var2, 0.8 * this.at(this.sv[var1], var2));
         return this.canyon(var1, var2, var4[0] - var7[0], var4[1] - var7[1], var7[0], var7[1], var5);
      }
   }

   private double axis(double var1, double var3, double var5) {
      long var7 = Math.floorDiv((long)Math.floor(var1), 2);
      long var9 = Math.floorDiv((long)Math.floor(var3), 2);
      int var11 = Math.floorMod(Math.round(var5 * 8.0 / Math.PI), 8);
      long var12 = (var7 & 1048575L) << 24 | (var9 & 1048575L) << 4 | var11;
      Double var14 = this.axes.get(var12);
      if (var14 != null) {
         return var14;
      } else {
         var1 = (var7 + 0.5) * 2.0;
         var3 = (var9 + 0.5) * 2.0;
         var5 = Math.PI * var11 / 8.0;
         double[] var15 = new double[8];

         for (int var16 = 0; var16 < 8; var16++) {
            double var17 = Math.cos(Math.PI * var16 / 8.0);
            double var19 = Math.sin(Math.PI * var16 / 8.0);

            for (double var21 = -1.5; var21 <= 1.5; var21++) {
               double var23 = var1 - var21 * var19;
               double var25 = var3 + var21 * var17;

               for (byte var27 = -1; var27 <= 1; var27 += 2) {
                  for (int var28 = 1; var28 <= 8 && !(this.relief.at(var23 + var27 * var28 * var17, var25 + var27 * var28 * var19) > this.wallFrom); var28++) {
                     var15[var16]++;
                  }
               }
            }
         }

         int var34 = 0;

         for (int var35 = 1; var35 < 8; var35++) {
            double var18 = var15[var35] - var15[(var35 + 4) % 8];
            double var20 = var15[var34] - var15[(var34 + 4) % 8];
            if (var18 > var20 || var18 == var20 && off(var35, var5) < off(var34, var5)) {
               var34 = var35;
            }
         }

         double var36 = var15[var34] - var15[(var34 + 4) % 8] < 0.3 * var15[var34] ? Double.NaN : Math.PI * var34 / 8.0;
         this.axes.put(var12, var36);
         return var36;
      }
   }

   double reach(int var1) {
      return this.reach[var1];
   }

   double heading(int var1, int var2) {
      return this.heading[var1][var2];
   }

   static double rounded(double var0) {
      if (var0 <= 4.0) {
         return Math.round(2.0 * var0) / 2.0;
      } else {
         double var2 = Math.log(1.1);
         return Math.exp(Math.round(Math.log(var0) / var2) * var2);
      }
   }

   private static GroundDust.Rings rings(double var0, double var2, double var4, DustModel.Surface var6, double var7) {
      String var9 = var0 + "/" + var2 + "/" + var4 + "/" + var6.threshold() + "/" + var7;
      synchronized (CACHE) {
         GroundDust.Rings var11 = CACHE.get(var9);
         if (var11 != null) {
            return var11;
         }
      }

      double var30 = CloudModel.equivalentKt(var0);
      double[] var12 = new double[24];
      double[] var13 = new double[24];
      double[] var14 = new double[24];
      double[] var15 = new double[24];
      double[] var16 = new double[24];
      double[] var17 = new double[24];
      boolean[] var18 = new boolean[24];

      for (int var19 = 0; var19 < 24; var19++) {
         double var20 = var19 == 0 ? 0.0 : 0.1 * Math.pow(var7 / 0.1, var19 / 24.0);
         double var22 = 0.1 * Math.pow(var7 / 0.1, (var19 + 1.0) / 24.0);
         double var24 = var19 == 0 ? 0.5 * var22 : Math.sqrt(var20 * var22);
         DustModel.Column var26 = DustModel.chemical(var24, var2, var30, var4, var6);
         var13[var19] = HobBlast.arrivalSeconds(var24, var2, var30);
         var14[var19] = var26.positive();
         var12[var19] = var26.mass() * Math.PI * (var22 * var22 - var20 * var20);
         var15[var19] = var26.first();
         var16[var19] = var26.stem();
         var17[var19] = var26.stemFrom();
         var18[var19] = var24 * var24 + var2 * var2 <= var4 * var4;
      }

      GroundDust.Rings var31 = new GroundDust.Rings(var12, var13, var14, var15, var16, var17, var18);
      synchronized (CACHE) {
         CACHE.put(var9, var31);
         return var31;
      }
   }

   static double time(int var0) {
      return 0.01 * (Math.pow(1.12, var0) - 1.0);
   }

   private static double node(double var0) {
      return Math.min(111.0, Math.log(1.0 + Math.max(var0, 0.0) / 0.01) / Math.log(1.12));
   }

   private double at(double[] var1, double var2) {
      if (var2 != this.nodeT) {
         this.nodeT = var2;
         this.nodeAt = node(var2);
      }

      double var4 = this.nodeAt;
      int var6 = (int)Math.min((double)(var1.length - 2), Math.floor(var4));
      return var1[var6] + (var1[var6 + 1] - var1[var6]) * (var4 - var6);
   }

   double path(double var1) {
      return Math.max(1.0, this.groundWind) * var1;
   }

   private double sigmaV(double var1, double var3) {
      double var5 = var1 / 2.5;
      double var7 = CloudModel.spreadV(this.air.spread(), this.path(var3));
      return Math.max(0.05, Math.sqrt(var5 * var5 + var7 * var7));
   }

   private double under(double var1) {
      double var3 = Math.max(this.stemReach, 0.001);
      double var5 = this.groundWind * var1;
      double var7 = Math.max(0.0, Math.min(1.0, (var5 - 0.5 * var3) / (0.5 * var3)));
      return 1.0 - var7 * var7 * (3.0 - 2.0 * var7);
   }

   private double liftedShare(int var1, int var2, double var3) {
      double var5 = var3 - this.arrival[var1][var2];
      return var5 <= 0.0 ? 0.0 : DustModel.lifted(var5 / Math.max(this.positive[var1][var2], 1.0E-6));
   }

   private double ringNow(int var1, int var2, double var3) {
      double var5 = this.mass[var1][var2] * this.liftedShare(var1, var2, var3);
      if (var5 <= 0.0) {
         return 0.0;
      } else {
         double var7 = Math.exp(-this.stem[var1][var2] * this.at(this.stemTime, var3) / 90.0);
         return var5 * DustModel.extinctionAloft(this.at(this.settled[this.annulus[var2]], var3)) * var7;
      }
   }

   private double massNow(int var1, int var2, double var3) {
      double var5 = this.mass[var1][var2] * this.liftedShare(var1, var2, var3);
      if (var5 <= 0.0) {
         return 0.0;
      } else {
         double var7 = Math.exp(-this.stem[var1][var2] * this.at(this.stemTime, var3) / 90.0);
         return var5 * DustModel.airborne(this.at(this.settled[this.annulus[var2]], var3)) * var7;
      }
   }

   private double waveTop(int var1, int var2, double var3) {
      double var5 = var3 - this.arrival[var1][var2];
      return var5 <= 0.0 ? 0.0 : this.first[var1][var2] * Math.pow(Math.min(1.0, var5 / Math.max(this.positive[var1][var2], 1.0E-6)), 0.8333333333333334);
   }

   public double underBall(double var1) {
      double var3 = 0.0;

      for (int var5 = 0; var5 < 8; var5++) {
         for (int var6 = 0; var6 < 24; var6++) {
            if (this.ball[var5][var6]) {
               var3 += this.mass[var5][var6] * this.liftedShare(var5, var6, var1);
            }
         }
      }

      return var3;
   }

   public double drawn(double var1) {
      return this.at(this.drawn, var1);
   }

   public double front(double var1) {
      double var3 = 0.0;

      for (int var5 = 0; var5 < 8; var5++) {
         var3 = Math.max(var3, this.front(var5, var1));
      }

      return var3;
   }

   double front(int var1, double var2) {
      if (this.skirt) {
         return this.skirtR * this.reach[var1] * Math.max(0.0, var2) / 0.5;
      } else if (!(this.r[23] <= 0.0) && !(var2 <= this.arrival[var1][0])) {
         for (int var4 = 1; var4 < 24; var4++) {
            if (this.arrival[var1][var4] > var2) {
               return this.r[var4 - 1]
                  + (this.r[var4] - this.r[var4 - 1])
                     * (var2 - this.arrival[var1][var4 - 1])
                     / Math.max(this.arrival[var1][var4] - this.arrival[var1][var4 - 1], 1.0E-9);
            }
         }

         return this.r[23] + 343.0 * (var2 - this.arrival[var1][23]);
      } else {
         return 0.0;
      }
   }

   double stretch(double var1) {
      return Math.sqrt(1.0 + this.at(this.slump, var1) / this.slumpFrom);
   }

   static double fall(double var0, double var2, double var4, double var6) {
      return var0 <= 0.0 ? 0.0 : fall(radius(var2, var4), buoyancy(var0), var6);
   }

   static double radius(double var0, double var2) {
      return Math.cbrt((Math.PI * 6) * var0 * var0 * 1.25 * var2 / (Math.PI * 4));
   }

   static double buoyancy(double var0) {
      return 29.41995 * Math.max(var0, 0.0) / 1.225 / (Math.PI * 4);
   }

   static double fall(double var0, double var2, double var4) {
      if (!(var2 <= 0.0) && !(var4 <= 0.0)) {
         double var6 = 0.285;
         double var8 = var0 * var0 * var0 * var0;
         return (Math.sqrt(Math.sqrt(var8 + 2.0 * var6 * var2 * var4 * var4)) - var0) / var6;
      } else {
         return 0.0;
      }
   }

   public void blobs(double var1, double var3, GroundDust.Blobs var5) {
      this.emit(var1, var3, true, (var1x, var3x, var5x, var7, var9, var11, var13, var15) -> var5.blob(var1x, var3x, var5x, var7, var9, var11));
      this.preparedNode = pathNode(var1);
   }

   public void maintain(double var1) {
      if (!(var1 < PATH[2]) && !(this.total <= 0.0) && pathNode(var1) != this.preparedNode) {
         this.emit(var1, 1.0, true, DISCARD);
         this.preparedNode = pathNode(var1);
      }
   }

   private static int pathNode(double var0) {
      int var2 = Arrays.binarySearch(PATH, var0);
      return Math.min(PATH.length - 2, var2 < 0 ? -var2 - 2 : var2);
   }

   public void bounds(double var1, double var3, double var5, SmokeBounds var7) {
      if (!(this.total <= 0.0) && !(var1 <= 0.0)) {
         int var8 = (int)node(var1);
         if (!(this.boundWidth[var8] < 0.0)) {
            double var9 = this.boundInitialV;
            double var11 = Double.POSITIVE_INFINITY;
            double var13 = 0.0;

            for (double[] var18 : this.sv) {
               double var19 = this.at(var18, var1);
               double var21 = this.air.wind(Math.max(2.0, 0.8 * var19)) * var1;
               var9 = Math.max(var9, var19);
               var11 = Math.min(var11, var21);
               var13 = Math.max(var13, var21);
            }

            double var35 = this.boundRadius[var8] * this.stretch(var1);
            double var36 = CloudModel.spreadH(this.air.spread(), this.path(var1));
            double var37 = Math.max(Math.hypot(this.boundWidth[var8] * this.stretch(var1), var36), var9);
            double var38 = (this.walled ? 6.0 : 2.0) * var35 + 1.5 + 10.0 * var37;
            double var23;
            double var25;
            double var27;
            double var29;
            if (this.walled) {
               double var31 = 2.0 * Math.hypot(this.air.windX(), this.air.windZ()) * (this.windForward[var8] + this.windBackward[var8]);
               var23 = var27 = -var31;
               var29 = var31;
               var25 = var31;
            } else {
               double var39 = var11 - this.windForward[var8];
               double var33 = var13 + this.windBackward[var8];
               var23 = Math.min(this.air.windX() * var39, this.air.windX() * var33);
               var25 = Math.max(this.air.windX() * var39, this.air.windX() * var33);
               var27 = Math.min(this.air.windZ() * var39, this.air.windZ() * var33);
               var29 = Math.max(this.air.windZ() * var39, this.air.windZ() * var33);
            }

            var7.box(var23 - var38, var3 - 10.0 * var37, var27 - var38, var25 + var38, var5 + 10.0 * var37 + 0.8 * var9, var29 + var38);
         }
      }
   }

   void probe(double var1, GroundDust.Probe var3) {
      this.emit(var1, 1.0, true, var3);
   }

   private void emit(double var1, double var3, boolean var5, GroundDust.Probe var6) {
      if (!(this.total <= 0.0) && !(var1 <= 0.0)) {
         double[][] var7 = new double[ANNULI][8];
         double[][] var8 = new double[ANNULI][8];
         double[][] var9 = new double[ANNULI][8];
         double[][] var10 = new double[ANNULI][8];
         double[][] var11 = new double[ANNULI][8];
         double[][] var12 = new double[ANNULI][8];

         for (int var13 = 0; var13 < 8; var13++) {
            for (int var14 = 0; var14 < 24; var14++) {
               if (!this.ball[var13][var14]) {
                  int var15 = this.annulus[var14];
                  if (var5) {
                     var12[var15][var13] = var12[var15][var13] + this.massNow(var13, var14, var1);
                  }

                  double var16 = this.ringNow(var13, var14, var1);
                  if (!(var16 <= 0.0)) {
                     var7[var15][var13] = var7[var15][var13] + var16;
                     var8[var15][var13] = var8[var15][var13] + var16 * this.r[var14];
                     var9[var15][var13] = var9[var15][var13] + var16 * this.r[var14] * this.r[var14];
                     if (var1 - this.arrival[var13][var14] < this.positive[var13][var14]) {
                        var10[var15][var13] = var10[var15][var13] + var16;
                        var11[var15][var13] = var11[var15][var13] + var16 * this.waveTop(var13, var14, var1);
                     }
                  }
               }
            }
         }

         double var53 = CloudModel.spreadH(this.air.spread(), this.path(var1));
         double var54 = this.stretch(var1);

         for (int var17 = 0; var17 < ANNULI; var17++) {
            double var18 = this.at(this.sv[var17], var1);

            for (int var20 = 0; var20 < 8; var20++) {
               double var21 = var7[var17][var20];
               if (!(var21 <= 1.0E-9)) {
                  double var23 = var18;
                  if (var10[var17][var20] > 0.0) {
                     var23 = var10[var17][var20] / var21 * Math.max(0.05, var11[var17][var20] / var10[var17][var20] / 2.5)
                        + (1.0 - var10[var17][var20] / var21) * var18;
                  }

                  double var25 = 0.8 * var23;
                  double var27 = var8[var17][var20] / var21;
                  double var29 = Math.max(0.0, var9[var17][var20] / var21 - var27 * var27);
                  double var31 = Math.max(Math.sqrt(var29) * this.reach[var20], Math.PI * var27 / 8.0 / 1.25 * this.openArc[var20][var17]);
                  var27 *= this.reach[var20];
                  double var33 = var27 * var54;
                  double[] var35 = edge(var33, Math.max(Math.hypot(var31 * var54, var53), var23), var31, var23, this.front(var20, var1));
                  var33 = var35[0];
                  double var36 = var35[1];
                  double var38 = this.heading[var20][var17];
                  double var40 = var27;
                  if (this.walled && var33 > 0.0) {
                     double[] var42 = this.open(var20, var17, var33);
                     var38 = var42[0];
                     var27 *= var42[1] / var33;
                     var33 = var42[1];
                  }

                  double var57 = Math.cos(var38);
                  double var44 = Math.sin(var38);
                  double[] var46 = this.drift(var1, var25);
                  double[] var47 = var5
                     ? this.level(var20, var17, var1, this.walled ? var40 : var27, var57, var44, var31)
                     : new double[]{this.surface[var20][var17], 0.0, 0.0};
                  double var48 = var46[0] + var33 * var57 - var47[1];
                  double var50 = var46[1] + var33 * var44 - var47[2];
                  if (this.walled) {
                     double[] var52 = this.out(var48, var50, var47[0] + var25);
                     var48 = var52[0];
                     var50 = var52[1];
                  }

                  var6.blob(var48, var47[0] + var25, var50, var36, var23, var21 * var3, var12[var17][var20], this.surface[var20][var17]);
               }
            }
         }
      }
   }

   private static double[] edge(double var0, double var2, double var4, double var6, double var8) {
      if (var0 + 4.0 * var2 > var8) {
         var2 = Math.max((var8 - var0) / 4.0, Math.min(var2, Math.max(var4, var6)));
         var0 = Math.max(0.0, Math.min(var0, var8 - 4.0 * var2));
         if (var0 + 4.0 * var2 > var8) {
            var2 = Math.max(var8 / 4.0, var6);
         }
      }

      return new double[]{var0, var2};
   }

   private double airborne(int var1, int var2, double var3) {
      double var5 = 0.0;

      for (int var7 = 0; var7 < 24; var7++) {
         if (this.annulus[var7] == var2 && !this.ball[var1][var7]) {
            var5 += this.massNow(var1, var7, var3);
         }
      }

      return var5;
   }

   private double[] level(int var1, int var2, double var3, double var5, double var7, double var9, double var11) {
      if (var3 < PATH[2]) {
         this.paths[var2][var1] = null;
         double[] var19 = this.place(var1, var2, var3, var5, var7, var9, var11);
         double var21 = this.under(var19[0], var19[1], 0.5 * this.width(var2, var3, var11));
         double var16 = this.begin(var1, var2, var21, var7, var9, var19);
         double[] var18 = this.young(var2, var3, var19, var16);
         return new double[]{var16, var18[0], var18[1]};
      } else {
         GroundDust.Path var13 = this.paths[var2][var1];
         if (var13 == null || PATH[var13.node] > var3) {
            var13 = new GroundDust.Path();
            var13.node = 2;
            var13.now = new GroundDust.Track();
            double[] var14 = this.place(var1, var2, PATH[2], var5, var7, var9, var11);
            double var15 = this.under(var14[0], var14[1], 0.5 * this.width(var2, PATH[2], var11));
            var13.now.level = this.begin(var1, var2, var15, var7, var9, var14);
            var13.now.seen = var15;
            double[] var17 = this.young(var2, PATH[2], var14, var13.now.level);
            var13.now.heldX = var17[0];
            var13.now.heldZ = var17[1];
            var13.next = var13.now.copy();
            this.step(var13.next, var1, var2, PATH[2], PATH[3], var5, var7, var9, var11);
            this.paths[var2][var1] = var13;
         }

         int var22 = pathNode(var3);

         while (var22 > var13.node) {
            SmokePreparation.checkpoint();
            GroundDust.Track var20 = var13.next.copy();
            this.step(var20, var1, var2, PATH[var13.node + 1], PATH[var13.node + 2], var5, var7, var9, var11);
            var13.node++;
            var13.now = var13.next;
            var13.next = var20;
         }

         double var23 = Math.max(0.0, Math.min(1.0, (var3 - PATH[var13.node]) / (PATH[var13.node + 1] - PATH[var13.node])));
         return new double[]{
            var13.now.level + var23 * (var13.next.level - var13.now.level),
            var13.now.heldX + var23 * (var13.next.heldX - var13.now.heldX),
            var13.now.heldZ + var23 * (var13.next.heldZ - var13.now.heldZ)
         };
      }
   }

   private double begin(int var1, int var2, double var3, double var5, double var7, double[] var9) {
      double var10 = this.surface[var1][var2];
      if (Double.isNaN(var3)) {
         return var10;
      } else if (!(var3 <= var10)) {
         double var12 = this.skirt ? 0.0 : BANDS[var2] * var5;
         double var14 = this.skirt ? 0.0 : BANDS[var2] * var7;
         double var16 = Math.hypot(var9[0] - var12, var9[1] - var14);
         int var18 = (int)Math.max(1.0, Math.min(32.0, Math.ceil(var16)));
         double var19 = Math.max(1.0, var16 / var18);
         double var21 = this.skirt ? var10 : this.relief.at(var12, var14);

         for (int var23 = 1; var23 <= var18; var23++) {
            double var24 = this.relief.at(var12 + (var9[0] - var12) * var23 / var18, var14 + (var9[1] - var14) * var23 / var18);
            if (!Double.isNaN(var24)) {
               if (!Double.isNaN(var21) && Math.abs(var24 - var21) > 1.0 * var19 + 1.0) {
                  return var10;
               }

               var21 = var24;
            }
         }

         return var3;
      } else {
         return this.skirt && var3 < var10 - 1.0 ? var10 : var3;
      }
   }

   private double width(int var1, double var2, double var4) {
      return Math.max(Math.hypot(var4 * this.stretch(var2), CloudModel.spreadH(this.air.spread(), this.path(var2))), this.at(this.sv[var1], var2));
   }

   private double[] place(int var1, int var2, double var3, double var5, double var7, double var9, double var11) {
      double var13 = this.at(this.sv[var2], var3);
      double[] var15 = this.drift(var3, 0.8 * var13);
      double var16 = var5 * this.stretch(var3);
      if (this.walled) {
         var16 = edge(var16, this.width(var2, var3, var11), var11, var13, this.front(var1, var3))[0];
      }

      if (this.walled && var16 > 0.0) {
         double[] var18 = this.open(var1, var2, var16);
         return new double[]{var15[0] + var18[1] * Math.cos(var18[0]), var15[1] + var18[1] * Math.sin(var18[0])};
      } else {
         return new double[]{var15[0] + var16 * var7, var15[1] + var16 * var9};
      }
   }

   double under(double var1, double var3, double var5) {
      double[] var7 = new double[FOOTPRINT.length];
      int var8 = 0;

      for (double[] var12 : FOOTPRINT) {
         double var13 = this.relief.at(var1 + var5 * var12[0], var3 + var5 * var12[1]);
         if (!Double.isNaN(var13)) {
            var7[var8++] = var13;
         }
      }

      if (var8 == 0) {
         return Double.NaN;
      } else {
         Arrays.sort(var7, 0, var8);
         return var7[Math.min(var8 - 1, var8 / 6)];
      }
   }

   private void step(GroundDust.Track var1, int var2, int var3, double var4, double var6, double var8, double var10, double var12, double var14) {
      double[] var16 = this.place(var2, var3, var4, var8, var10, var12, var14);
      double[] var17 = this.place(var2, var3, var6, var8, var10, var12, var14);
      double var18 = var17[0] - var16[0];
      double var20 = var17[1] - var16[1];
      double var22 = Math.hypot(var18, var20);
      double var24 = 0.5 * this.width(var3, var6, var14);
      int var26 = (int)Math.max(1.0, Math.min(16.0, Math.ceil(var22 / Math.max(1.0, var24))));
      if (this.walled) {
         var26 = (int)Math.max((double)var26, Math.min(16.0, Math.ceil(var22)));
      }

      double[] var27 = this.drift(var4, 0.8 * this.at(this.sv[var3], var4));
      double[] var28 = this.drift(var6, 0.8 * this.at(this.sv[var3], var6));
      double var29 = Math.max(0.0, var24 - 0.5 * this.width(var3, var4, var14)) / var26;
      double var31 = 1.0 * Math.max(1.0, var22 / var26 + var29);
      double var33 = 0.5 * Math.hypot(var28[0] - var27[0], var28[1] - var27[1]) / var26;

      for (int var35 = 1; var35 <= var26; var35++) {
         double var36 = (double)var35 / var26;
         double var38 = var4 + var36 * (var6 - var4);
         if (this.walled) {
            double[] var40 = this.canyon(
               var3,
               var38,
               var16[0] + (var36 - 1.0 / var26) * var18 - var1.heldX,
               var16[1] + (var36 - 1.0 / var26) * var20 - var1.heldZ,
               (var28[0] - var27[0]) / var26,
               (var28[1] - var27[1]) / var26,
               var1.level
            );
            var1.heldX = var1.heldX + var40[0];
            var1.heldZ = var1.heldZ + var40[1];
            double var41 = Math.max(this.wallFrom, var1.level + 0.8 * this.at(this.sv[var3], var38));
            if (this.relief.at(var16[0] + var36 * var18 - var1.heldX, var16[1] + var36 * var20 - var1.heldZ) > var41) {
               var1.heldX = var1.heldX + (var18 - (var28[0] - var27[0])) / var26;
               var1.heldZ = var1.heldZ + (var20 - (var28[1] - var27[1])) / var26;
            }
         }

         double var44 = this.under(var16[0] + var36 * var18 - var1.heldX, var16[1] + var36 * var20 - var1.heldZ, var24);
         double var42 = var1.seen;
         if (Double.isNaN(var44)) {
            if (var1.falling) {
               fallTo(var1, Math.min(Double.isNaN(var1.seen) ? this.lowest(var2) : var1.seen, var1.level), var38, var33);
            }
         } else if (var44 > var1.level) {
            if (var44 - var1.level > Math.max(var31, 2.0 * this.at(this.sv[var3], var38))) {
               var1.heldX += (1.0 - (var35 - 1.0) / var26) * var18;
               var1.heldZ += (1.0 - (var35 - 1.0) / var26) * var20;
               if (var1.falling) {
                  fallTo(var1, Math.min(Double.isNaN(var1.seen) ? this.lowest(var2) : var1.seen, var1.level), var6, var33);
               }

               return;
            }

            var1.seen = var44;
            var1.level = Math.min(var44, var1.level + 1.0 * var22 / var26);
            var1.falling = false;
         } else {
            var1.seen = var44;
            if (var44 >= var1.level - var31 - 1.0) {
               var1.level = var44;
               var1.falling = false;
            } else {
               if (var1.falling && !Double.isNaN(var42) && var42 - var44 <= var31 + 1.0) {
                  var1.level = var1.level - Math.max(0.0, var42 - var44);
               }

               if (!var1.falling) {
                  var1.falling = true;
                  var1.from = var1.level;
                  var1.since = var4 + (var36 - 0.5 / var26) * (var6 - var4);
                  var1.r0 = radius(this.width(var3, var1.since, var14), this.at(this.sv[var3], var1.since));
                  var1.f = buoyancy(this.airborne(var2, var3, var1.since));
               }

               fallTo(var1, var44, var38, var33);
            }
         }
      }
   }

   private static void fallTo(GroundDust.Track var0, double var1, double var3, double var5) {
      double var7 = Math.min(var0.from - fall(var0.r0, var0.f, var3 - var0.since), var0.level - var5);
      if (var7 <= var1) {
         var0.level = var1;
         var0.falling = false;
      } else {
         var0.level = var7;
      }
   }

   private double lowest(int var1) {
      double var2 = Double.POSITIVE_INFINITY;

      for (double var7 : this.surface[var1]) {
         var2 = Math.min(var2, var7);
      }

      return var2;
   }

   public double[] drift(double var1, double var3) {
      double var5 = this.air.wind(Math.max(2.0, var3)) * Math.max(var1, 0.0);
      return new double[]{this.air.windX() * var5, this.air.windZ() * var5};
   }

   double tau(double var1) {
      double[] var3 = new double[]{0.0};
      this.emit(
         var1,
         1.0,
         false,
         (var1x, var3x, var5, var7, var9, var11, var13, var15) -> var3[0] = Math.max(var3[0], DustModel.K_MIX * var11 / ((Math.PI * 2) * var7 * var9))
      );
      return var3[0];
   }

   private double lifeSeconds() {
      if (this.total <= 0.0) {
         return 0.0;
      } else {
         double var1 = 0.0;

         for (int var3 = 1; var3 < 112 && time(var3) <= 3600.0; var3++) {
            if (this.tau(time(var3)) >= 0.02) {
               var1 = time(var3);
            }
         }

         return var1 <= 0.0 ? 0.0 : Math.min(3600.0, var1 * 1.12);
      }
   }

   static {
      ArrayList<Double> var0 = new ArrayList<>();

      for (double var1 = 0.0; var1 <= 3600.0; var1 += Math.min(2.0, Math.max(0.25, 0.02 * var1))) {
         var0.add(var1);
      }

      PATH = var0.stream().mapToDouble(Double::doubleValue).toArray();
      FOOTPRINT = new double[][]{
         {0.0, 0.0},
         {1.0, 0.0},
         {-1.0, 0.0},
         {0.0, 1.0},
         {0.0, -1.0},
         {0.62, 0.0},
         {-0.62, 0.0},
         {0.0, 0.62},
         {0.0, -0.62},
         {0.71, 0.71},
         {-0.71, 0.71},
         {0.71, -0.71},
         {-0.71, -0.71}
      };
   }

   public interface Blobs {
      void blob(double var1, double var3, double var5, double var7, double var9, double var11);
   }

   public record Ground(double[][] loose, double[][] covered, double[][] hard, double[][] height, GroundDust.Relief relief) {
      public static final GroundDust.Ground BARE = uniform(1.0, 0.0);

      public Ground(double[][] var1, double[][] var2) {
         this(var1, var2, filled(0.0), filled(Double.NaN), GroundDust.Relief.UNKNOWN);
      }

      public static GroundDust.Ground uniform(double var0, double var2) {
         return new GroundDust.Ground(filled(var0), filled(var2));
      }

      public static double[][] filled(double var0) {
         double[][] var2 = new double[8][GroundDust.BANDS.length];

         for (double[] var6 : var2) {
            Arrays.fill(var6, var0);
         }

         return var2;
      }
   }

   private static final class Path {
      int node;
      GroundDust.Track now;
      GroundDust.Track next;
   }

   interface Probe {
      void blob(double var1, double var3, double var5, double var7, double var9, double var11, double var13, double var15);
   }

   @FunctionalInterface
   public interface Relief {
      GroundDust.Relief UNKNOWN = (var0, var2) -> Double.NaN;

      double at(double var1, double var3);
   }

   private record Rings(double[] mass, double[] arrival, double[] positive, double[] first, double[] stem, double[] stemFrom, boolean[] ball) {
   }

   private static final class Track {
      double level;
      double from;
      double since;
      double r0;
      double f;
      double seen = Double.NaN;
      double heldX;
      double heldZ;
      boolean falling;

      GroundDust.Track copy() {
         GroundDust.Track var1 = new GroundDust.Track();
         var1.heldX = this.heldX;
         var1.heldZ = this.heldZ;
         var1.seen = this.seen;
         var1.level = this.level;
         var1.from = this.from;
         var1.since = this.since;
         var1.r0 = this.r0;
         var1.f = this.f;
         var1.falling = this.falling;
         return var1;
      }
   }
}
