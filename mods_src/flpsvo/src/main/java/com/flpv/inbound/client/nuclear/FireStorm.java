package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.client.far.Sightline;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.util.noise.FastNoiseLite;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class FireStorm {
   static final double CELL = 32.0;
   static final int MAX_SIDE = 256;
   static final double DISTRICT_BLOCKS = 360.0;
   static final double SIGMA_DISTRICT = 0.75;
   static final double SIGMA_SPOT = 0.65;
   static final double SIGMA_EDGE = 0.35;
   static final double FULL_Q = 20.0;
   static final double IGNITE_SPREAD_S = 30.0;
   static final double BLOW_TICKS = 20.0;
   static final double FLAME_RISE_S = 12.0;
   static final double START = 0.3;
   static final double GROW_S = 80.0;
   static final double PEAK_S = 360.0;
   static final double DECAY_S = 540.0;
   static final double EMBERS = 0.2;
   static final double SMOKE_EMBERS = 0.45;
   static final double COLUMN_POWER = 1.4;
   static final double COLUMN_RISE_S = 25.0;
   static final int CHANNELS = 4;
   static final int FILL_FAST = 4;
   static final int FILL_SLOW = 20;
   static final double BEND_HEIGHT = 200.0;
   static final double PILLAR = 0.3;
   static final double SPREAD = 0.22;
   static final double UPDRAFT_MS = 25.0;
   final Detonation d;
   private final PallField pall;
   @Nullable
   private CompletableFuture<FireStorm.Grid> building;
   @Nullable
   private FireStorm.Grid grid;
   private boolean failed;
   private float[] map = new float[0];
   private int version;
   private double burning;
   private double filledAt = Double.NaN;
   private double youngUntil = Double.NaN;
   private double gate;
   private double seen = 1.0;
   private double[] whirlGround = new double[0];
   private float[] dry = new float[0];
   private boolean[] surveyed = new boolean[0];
   private int surveyAt;
   private boolean dirty;
   static final int SURVEY_CELLS = 128;
   static final int SURVEY_POINTS = 3;
   static final int MAX_WHIRLS = 4;
   static final double WHIRL_GAP = 250.0;
   static final double WHIRL_FIRST_S = 150.0;
   static final double WHIRL_EVERY_S = 140.0;

   static double bend(double var0, double var2) {
      double var4 = Math.max(var0, 0.0);
      return var4 * (1.0 + var4 / var2);
   }

   static double width(double var0, double var2) {
      return 0.3 * var2 + 0.22 * Math.max(var0, 0.0);
   }

   static double lod(double var0, double var2) {
      return log2(Math.max(2.0 * var0 / var2, 1.0));
   }

   static double glowLod(double var0, double var2) {
      return log2(Math.max(2.0 * Math.max(var0, 6.0) / var2, 1.0));
   }

   static double column(double var0, double var2) {
      return smooth(-40.0, 0.0, var0) * (1.0 - smooth(0.65 * var2, var2, var0));
   }

   private static double log2(double var0) {
      return Math.log(var0) / Math.log(2.0);
   }

   static double flame(double var0, double var2) {
      if (var0 <= 0.0) {
         return 0.0;
      } else {
         double var4 = 0.3 + 0.7 * (1.0 - Math.exp(-var0 / 80.0));
         return smooth(0.0, 12.0, var0) * var4 * decay(var0, var2, 0.2);
      }
   }

   static double smoke(double var0, double var2) {
      if (var0 <= 0.0) {
         return 0.0;
      } else {
         double var4 = 0.3 + 0.7 * (1.0 - Math.exp(-var0 / 80.0));
         return smooth(0.0, 18.0, var0) * var4 * decay(var0, var2, 0.45);
      }
   }

   private static double decay(double var0, double var2, double var4) {
      return var0 <= var2 ? 1.0 : var4 + (1.0 - var4) * Math.exp(-(var0 - var2) / 540.0);
   }

   FireStorm(Detonation var1, PallField var2) {
      this.d = var1;
      this.pall = var2;
      this.gate = var1.fires() ? 1.0 : 0.0;
   }

   @Nullable
   FireStorm.Grid grid() {
      if (this.grid == null && !this.failed) {
         if (this.building == null) {
            this.building = CompletableFuture.supplyAsync(() -> build(this.d, this.pall.fireReach()));
         }

         if (!this.building.isDone()) {
            return null;
         } else {
            try {
               this.grid = this.building.join();
            } catch (RuntimeException var2) {
               this.failed = true;
               Inbound.LOG.error("Nuclear firestorm: fire sources of strike #{} failed, no firestorm", this.d.id(), var2);
               return null;
            }

            if (this.grid.index.length == 0) {
               this.failed = true;
            }

            return this.grid;
         }
      } else {
         return this.grid;
      }
   }

   double total() {
      FireStorm.Grid var1 = this.grid;
      return var1 == null ? 0.0 : var1.total;
   }

   int cells() {
      FireStorm.Grid var1 = this.grid;
      return var1 == null ? 0 : var1.index.length;
   }

   boolean burningAt(double var1) {
      this.refresh(var1);
      return this.burning > 0.0;
   }

   double burning() {
      return this.burning;
   }

   double meanFlame() {
      int var1 = this.cells();
      return var1 == 0 ? 0.0 : this.burning / var1;
   }

   public List<FireStorm.Whirl> whirls() {
      FireStorm.Grid var1 = this.grid;
      return var1 == null ? List.of() : var1.whirls;
   }

   void seen(double var1) {
      this.seen = var1;
   }

   double trust() {
      return this.d.fires() ? Math.min(1.0, this.seen / 0.3) : 0.0;
   }

   void gate(double var1) {
      this.gate = var1;
   }

   double gate() {
      return this.gate;
   }

   void track(double var1, Sightline.Heights var3) {
      FireStorm.Grid var4 = this.grid;
      if (var4 != null) {
         if (this.whirlGround.length != var4.whirls.size()) {
            this.whirlGround = new double[var4.whirls.size()];
            Arrays.fill(this.whirlGround, Double.NaN);
         }

         for (int var5 = 0; var5 < this.whirlGround.length; var5++) {
            FireStorm.Whirl var6 = var4.whirls.get(var5);
            if (!(var1 < var6.startS() - 10.0) && !(var1 > var6.startS() + var6.lengthS())) {
               double var7 = var6.baseX(var1);
               double var9 = var6.baseZ(var1);
               double var11 = 0.0;
               int var13 = 0;

               for (int var14 = 0; var14 < 5; var14++) {
                  double var15 = var14 == 1 ? var6.radius() : (var14 == 2 ? -var6.radius() : 0.0);
                  double var17 = var14 == 3 ? var6.radius() : (var14 == 4 ? -var6.radius() : 0.0);
                  double var19 = var3.at(Mth.floor(var7 + var15), Mth.floor(var9 + var17));
                  if (!Double.isNaN(var19)) {
                     var11 += var19;
                     var13++;
                  }
               }

               if (var13 != 0) {
                  double var21 = var11 / var13;
                  this.whirlGround[var5] = Double.isNaN(this.whirlGround[var5]) ? var21 : this.whirlGround[var5] + 0.2 * (var21 - this.whirlGround[var5]);
               }
            }
         }
      }
   }

   void survey(FireStorm.Surface var1, double var2) {
      FireStorm.Grid var4 = this.grid;
      if (var4 != null && var4.index.length != 0) {
         if (this.dry.length != var4.index.length) {
            this.dry = new float[var4.index.length];
            Arrays.fill(this.dry, (float)(1.0 - var2));
            this.surveyed = new boolean[var4.index.length];
            this.surveyAt = 0;
            this.filledAt = Double.NaN;
         }

         double var5 = var4.side * var4.cell / 2.0;
         double var7 = var4.cell / 3.0;
         Vec3 var9 = this.d.burst();
         int var10 = Math.min(128, var4.index.length);

         for (int var11 = 0; var11 < var10; var11++) {
            int var12 = this.surveyAt;
            this.surveyAt = (this.surveyAt + 1) % var4.index.length;
            int var13 = var4.index[var12];
            double var14 = var9.x + var13 % var4.side * var4.cell - var5;
            double var16 = var9.z + var13 / var4.side * var4.cell - var5;
            int var18 = 0;
            int var19 = 0;

            for (int var20 = 0; var20 < 3; var20++) {
               for (int var21 = 0; var21 < 3; var21++) {
                  int var22 = var1.wet(Mth.floor(var14 + (var21 + 0.5) * var7), Mth.floor(var16 + (var20 + 0.5) * var7));
                  if (var22 >= 0) {
                     var18++;
                     var19 += var22;
                  }
               }
            }

            if (var18 != 0 || !this.surveyed[var12]) {
               this.surveyed[var12] = this.surveyed[var12] | var18 > 0;
               float var23 = var18 == 0 ? (float)(1.0 - var2) : 1.0F - (float)var19 / var18;
               if (var23 != this.dry[var12]) {
                  this.dry[var12] = var23;
                  this.dirty = true;
               }
            }
         }
      }
   }

   double dryAt(double var1, double var3) {
      FireStorm.Grid var5 = this.grid;
      if (var5 != null && this.dry.length == var5.index.length) {
         double var6 = var5.side * var5.cell / 2.0;
         int var8 = Mth.floor((var1 - this.d.burst().x + var6) / var5.cell);
         int var9 = Mth.floor((var3 - this.d.burst().z + var6) / var5.cell);
         if (var8 >= 0 && var9 >= 0 && var8 < var5.side && var9 < var5.side) {
            int var10 = Arrays.binarySearch(var5.index, var9 * var5.side + var8);
            return var10 < 0 ? 1.0 : this.dry[var10];
         } else {
            return 1.0;
         }
      } else {
         return 1.0;
      }
   }

   double whirlGround(int var1) {
      return var1 < this.whirlGround.length && !Double.isNaN(this.whirlGround[var1]) ? this.whirlGround[var1] : this.d.groundY();
   }

   double half() {
      FireStorm.Grid var1 = this.grid;
      return var1 == null ? 0.0 : var1.side * var1.cell / 2.0;
   }

   int side() {
      FireStorm.Grid var1 = this.grid;
      return var1 == null ? 0 : var1.side;
   }

   double cell() {
      FireStorm.Grid var1 = this.grid;
      return var1 == null ? 32.0 : var1.cell;
   }

   float[] map() {
      return this.map;
   }

   int version() {
      return this.version;
   }

   boolean refresh(double var1) {
      FireStorm.Grid var3 = this.grid();
      if (var3 == null) {
         return false;
      } else {
         if (!Double.isNaN(this.filledAt) && var1 >= this.filledAt) {
            double var4 = !this.young(var3, var1) && !this.dirty ? 20.0 : 4.0;
            if (var1 - this.filledAt < var4) {
               return false;
            }
         }

         if (this.map.length != var3.side * var3.side * 4) {
            this.map = new float[var3.side * var3.side * 4];
         }

         fill(var3, var1, this.pall.end(), this.dry.length == var3.index.length ? this.dry : null, this.map);
         this.dirty = false;
         double var7 = 0.0;

         for (byte var6 = 0; var6 < this.map.length; var6 += 4) {
            var7 += this.map[var6];
         }

         this.burning = var7;
         this.filledAt = var1;
         this.version++;
         return true;
      }
   }

   private boolean young(FireStorm.Grid var1, double var2) {
      if (Double.isNaN(this.youngUntil)) {
         this.youngUntil = Math.max(var1.lastStart() + 40.0 * Math.max(25.0, 12.0), var1.lastBlow() + 20.0);
      }

      return var2 < this.youngUntil;
   }

   static double morning(double var0, double var2) {
      return 1.0 - smooth(var2 - 1200.0, var2, var0);
   }

   static void fill(FireStorm.Grid var0, double var1, double var3, @Nullable float[] var5, float[] var6) {
      Arrays.fill(var6, 0.0F);
      double var7 = morning(var1, var3);
      if (!(var7 <= 0.0)) {
         for (int var9 = 0; var9 < var0.index.length; var9++) {
            double var10 = (var1 - var0.start[var9]) / 20.0;
            if (!(var10 <= 0.0)) {
               double var12 = var0.peak[var9];
               int var14 = var0.index[var9] * 4;
               double var15 = var5 == null ? 1.0 : var5[var9];
               double var17 = var0.strengthAt(var9, var1);
               double var19 = (var17 == var0.strength[var9] ? var0.column[var9] : Math.pow(var17, 1.4)) * smoke(var10, var12) * var7 * var15;
               var6[var14] = (float)(var17 * flame(var10, var12) * var7 * var15);
               var6[var14 + 1] = (float)var19;
               var6[var14 + 2] = (float)(var19 * Math.min(1.0, var10 / 25.0));
            }
         }
      }
   }

   static FireStorm.Grid build(Detonation var0, double var1) {
      if (var1 <= 0.0) {
         return empty(32.0, 0);
      } else {
         double var3 = Math.max(2.0, Math.min(32.0, 2.0 * var1 / 24.0));
         int var5 = Math.min(256, 2 * (int)Math.ceil(var1 * 1.05 / var3) + 2);
         double var6 = var5 * var3 / 2.0;
         double var8 = var0.surface() ? var0.fireballRadius() * 0.8 : 0.0;
         long var10 = var0.seed() ^ 4046345986L;
         FastNoiseLite var12 = new FastNoiseLite((int)(var10 ^ var10 >>> 32));
         FastNoiseLite var13 = new FastNoiseLite((int)(var10 * 31L + 11L));
         var12.SetNoiseType(FastNoiseLite.NoiseType.OpenSimplex2);
         var12.SetFrequency(0.0027777778F);
         var12.SetFractalType(FastNoiseLite.FractalType.FBm);
         var12.SetFractalOctaves(3);
         var13.SetDomainWarpType(FastNoiseLite.DomainWarpType.OpenSimplex2);
         var13.SetDomainWarpAmp(90.0F);
         var13.SetFrequency(0.0017361111F);
         Vec3 var14 = var0.burst();
         int var15 = var5 * var5;
         double[] var16 = new double[var15];
         boolean[] var17 = new boolean[var15];
         double var18 = 0.0;
         double var20 = 0.0;
         int var22 = 0;
         FastNoiseLite.Vector2 var23 = new FastNoiseLite.Vector2(0.0, 0.0);

         for (int var24 = 0; var24 < var5; var24++) {
            for (int var25 = 0; var25 < var5; var25++) {
               double var26 = (var25 + 0.5) * var3 - var6;
               double var28 = (var24 + 0.5) * var3 - var6;
               double var30 = Math.hypot(var26, var28);
               if (!(var30 > var1 * 1.05) && !(var30 < var8)) {
                  var23.x = var14.x + var26;
                  var23.y = var14.z + var28;
                  var13.DomainWarp(var23);
                  double var32 = var12.GetNoise(var23.x, var23.y);
                  var16[var24 * var5 + var25] = var32;
                  var17[var24 * var5 + var25] = true;
                  var18 += var32;
                  var20 += var32 * var32;
                  var22++;
               }
            }
         }

         if (var22 == 0) {
            return empty(var3, var5);
         } else {
            double var68 = var18 / var22;
            double var69 = Math.sqrt(Math.max(1.0E-9, var20 / var22 - var68 * var68));
            int[] var70 = new int[var22];
            float[] var29 = new float[var22];
            float[] var73 = new float[var22];
            float[] var31 = new float[var22];
            float[] var76 = new float[var22];
            float[] var33 = new float[var22];
            float[] var34 = new float[var22];
            int var35 = 0;
            double var36 = 0.0;

            for (int var38 = 0; var38 < var5; var38++) {
               for (int var39 = 0; var39 < var5; var39++) {
                  int var40 = var38 * var5 + var39;
                  if (var17[var40]) {
                     double var41 = (var39 + 0.5) * var3 - var6;
                     double var43 = (var38 + 0.5) * var3 - var6;
                     double var45 = Math.hypot(var41, var43);
                     double var47 = (var16[var40] - var68) / var69;
                     Vec3 var49 = new Vec3(var14.x + var41, var0.groundY() + 1.0, var14.z + var43);
                     double var50 = var0.fluence(var49) * Math.exp(0.35 * var47 - 0.06124999999999999);
                     if (!(var50 < 5.0)) {
                        double var52 = Math.min(1.0, var50 / 20.0);
                        double var54 = 1.0 - 0.5 * smooth(1.5, 2.5, var0.psi(var49));
                        double var56 = Math.exp(0.75 * var47 - 0.28125);
                        long var58 = hash(var10, var39, var38);
                        double var60 = Math.exp(0.65 * gauss(var58) - 0.21125000000000002);
                        double var62 = 0.6 * var52 * var56 * var60;
                        double var64 = var62 * var54;
                        if (!(var62 < 0.02)) {
                           var70[var35] = var40;
                           var29[var35] = (float)var64;
                           var73[var35] = (float)Math.pow(var64, 1.4);
                           var31[var35] = (float)var62;
                           double var66 = unit(var58 >>> 17);
                           var76[var35] = (float)(var0.flashTicks(var0.fluence(var49), 5.0) + 600.0 * var66 * var66);
                           var33[var35] = (float)var0.arrivalTicks(Math.hypot(var45, var14.y - var0.groundY()));
                           var34[var35] = (float)(360.0 * (0.7 + 0.6 * unit(var58 >>> 34)));
                           var36 += var64;
                           var35++;
                        }
                     }
                  }
               }
            }

            var70 = Arrays.copyOf(var70, var35);
            var29 = Arrays.copyOf(var29, var35);
            var73 = Arrays.copyOf(var73, var35);
            var31 = Arrays.copyOf(var31, var35);
            var76 = Arrays.copyOf(var76, var35);
            var33 = Arrays.copyOf(var33, var35);
            var34 = Arrays.copyOf(var34, var35);
            return new FireStorm.Grid(
               var5, var3, var70, var29, var73, var31, var76, var33, var34, var36, whirls(var0, var10, var5, var3, var6, var1, var70, var29, var76, var36)
            );
         }
      }
   }

   private static FireStorm.Grid empty(double var0, int var2) {
      return new FireStorm.Grid(var2, var0, new int[0], new float[0], new float[0], new float[0], new float[0], new float[0], new float[0], 0.0, List.of());
   }

   private static List<FireStorm.Whirl> whirls(
      Detonation var0, long var1, int var3, double var4, double var6, double var8, int[] var10, float[] var11, float[] var12, double var13
   ) {
      int var15 = (int)Math.max(1L, Math.min(4L, Math.round(Math.sqrt(var13) / 25.0)));
      Integer[] var16 = new Integer[var10.length];

      for (int var17 = 0; var17 < var16.length; var17++) {
         var16[var17] = var17;
      }

      Arrays.sort(var16, (var1x, var2) -> Float.compare(var11[var2], var11[var1x]));
      ArrayList<FireStorm.Whirl> var34 = new ArrayList<>();
      Random var18 = new Random(var1 ^ 14865L);

      for (int var19 = 0; var19 < var16.length && var34.size() < var15; var19++) {
         int var20 = var16[var19];
         int var21 = var10[var20];
         double var22 = (var21 % var3 + 0.5) * var4 - var6;
         double var24 = (var21 / var3 + 0.5) * var4 - var6;
         if (!(Math.hypot(var22, var24) > 0.8 * var8)) {
            boolean var26 = false;

            for (FireStorm.Whirl var28 : var34) {
               var26 |= Math.hypot(var28.x() - var0.burst().x - var22, var28.z() - var0.burst().z - var24) < 250.0 * Math.min(1.0, var8 / 1000.0);
            }

            if (!var26) {
               int var35 = var34.size();
               double var36 = var12[var20] / 20.0 + 150.0 + 140.0 * var35 + 60.0 * var18.nextDouble();
               double var30 = Math.min(14.0F, 6.0F + 3.0F * var11[var20]) * Math.min(1.0, var4 / 32.0 * 1.5);
               double var32 = (90.0 + 40.0 * var18.nextDouble()) * Math.min(1.0, var4 / 32.0 * 1.5);
               var34.add(
                  new FireStorm.Whirl(
                     var0.burst().x + var22,
                     var0.burst().z + var24,
                     var36,
                     45.0 + 45.0 * var18.nextDouble(),
                     var30,
                     var32,
                     var18.nextBoolean() ? 1 : -1,
                     var18.nextDouble() * 2.0 * Math.PI,
                     var18.nextDouble() * 100.0
                  )
               );
            }
         }
      }

      var34.sort((var0x, var1x) -> Double.compare(var0x.startS(), var1x.startS()));
      return List.copyOf(var34);
   }

   private static long hash(long var0, int var2, int var3) {
      long var4 = var0 ^ var2 * -7046029254386353131L ^ var3 * -4417276706812531889L;
      var4 ^= var4 >>> 33;
      var4 *= -49064778989728563L;
      var4 ^= var4 >>> 33;
      var4 *= -4265267296055464877L;
      return var4 ^ var4 >>> 33;
   }

   private static double unit(long var0) {
      return ((var0 & 131071L) + 0.5) / 131072.0;
   }

   private static double gauss(long var0) {
      double var2 = unit(var0);
      double var4 = unit(var0 >>> 20);
      return Math.max(-3.0, Math.min(3.0, Math.sqrt(-2.0 * Math.log(var2)) * Math.cos((Math.PI * 2) * var4)));
   }

   static double smooth(double var0, double var2, double var4) {
      double var6 = Math.max(0.0, Math.min(1.0, (var4 - var0) / (var2 - var0)));
      return var6 * var6 * (3.0 - 2.0 * var6);
   }

   record Grid(
      int side,
      double cell,
      int[] index,
      float[] strength,
      float[] column,
      float[] before,
      float[] start,
      float[] arrival,
      float[] peak,
      double total,
      List<FireStorm.Whirl> whirls
   ) {
      double lastStart() {
         double var1 = 0.0;

         for (float var6 : this.start) {
            var1 = Math.max(var1, (double)var6);
         }

         return var1;
      }

      double lastBlow() {
         double var1 = 0.0;

         for (int var3 = 0; var3 < this.arrival.length; var3++) {
            if (this.before[var3] != this.strength[var3]) {
               var1 = Math.max(var1, (double)this.arrival[var3]);
            }
         }

         return var1;
      }

      double strengthAt(int var1, double var2) {
         if (var2 <= this.arrival[var1]) {
            return this.before[var1];
         } else {
            return var2 >= this.arrival[var1] + 20.0
               ? this.strength[var1]
               : this.before[var1] + (this.strength[var1] - this.before[var1]) * FireStorm.smooth(this.arrival[var1], this.arrival[var1] + 20.0, var2);
         }
      }
   }

   @FunctionalInterface
   interface Surface {
      int wet(int var1, int var2);
   }

   public record Whirl(double x, double z, double startS, double lengthS, double radius, double height, int spin, double driftDir, double phase) {
      static final double DRIFT = 1.5;

      public double strength(double var1) {
         double var3 = var1 - this.startS;
         return !(var3 <= 0.0) && !(var3 >= this.lengthS)
            ? FireStorm.smooth(0.0, 8.0, var3) * (1.0 - FireStorm.smooth(this.lengthS - 12.0, this.lengthS, var3))
            : 0.0;
      }

      public double baseX(double var1) {
         return this.x + Math.cos(this.driftDir) * 1.5 * Math.max(0.0, var1 - this.startS);
      }

      public double baseZ(double var1) {
         return this.z + Math.sin(this.driftDir) * 1.5 * Math.max(0.0, var1 - this.startS);
      }
   }
}
