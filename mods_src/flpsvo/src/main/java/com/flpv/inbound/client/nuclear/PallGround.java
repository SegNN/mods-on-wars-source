package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.client.far.FarTerrain;
import com.flpv.inbound.client.far.Sightline;
import com.flpv.inbound.client.fx.layer.PallPass;
import com.flpv.inbound.nuclear.Detonation;
import java.util.Arrays;
import java.util.Comparator;
import java.util.stream.IntStream;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class PallGround {
   static final int SIDE = 128;
   static final double MIN_CELL = 16.0;
   static final int PER_TICK = 128;
   static final int FILL_TICKS = 20;
   static final double GROW = 1.25;
   static final double AROUND_EYE_M = 2000.0;
   static final float TRACE = 0.001F;
   private static final int LEVELS = Integer.numberOfTrailingZeros(128) + 1;
   private static final int[] ORDER = IntStream.range(0, 16384)
      .boxed()
      .sorted(Comparator.comparingDouble(var0 -> Mth.square(var0 % 128 + 0.5 - 64.0) + Mth.square(var0 / 128 + 0.5 - 64.0)))
      .mapToInt(Integer::intValue)
      .toArray();
   private final PallField pall;
   private final Detonation d;
   private final double cx;
   private final double cz;
   private final double groundY;
   private double half;
   private double cell;
   private float[] known = new float[16384];
   private float[] knownWet = new float[16384];
   private final float[] map = new float[32768];
   private float lo;
   private float hi;
   private float filledUnder;
   private boolean water;
   private boolean land;
   private int next;
   private int version;
   private int sinceFill;
   private boolean dirty;
   private static final float[][] V = new float[LEVELS][];
   private static final float[][] W = new float[LEVELS][];
   private static final int[] SOURCE = new int[16384];
   private static final float[] DIST = new float[16384];
   private static final int EPICENTRE = 16384;

   PallGround(Detonation var1, PallField var2) {
      this(var1, var2, 0.0);
   }

   PallGround(Detonation var1, PallField var2, double var3) {
      this.pall = var2;
      this.d = var1;
      this.cx = var1.burst().x;
      this.cz = var1.burst().z;
      this.groundY = var1.groundY();
      Arrays.fill(this.known, Float.NaN);
      Arrays.fill(this.knownWet, Float.NaN);
      this.resize(var3 > 0.0 ? var3 : var2.extent(0.0) * 1.25);
      this.fill();
   }

   double half() {
      return this.half;
   }

   int version() {
      return this.version;
   }

   boolean hasWater() {
      return this.water;
   }

   boolean hasLand() {
      return this.land;
   }

   void survey(double var1, double var3, double var5, @Nullable Sightline.Heights var7, @Nullable FarTerrain.Water var8) {
      double var9 = Math.max(var3, Math.min(this.pall.extent(var1), Math.max(this.pall.sourceExtent(var1), var5 + this.d.blocks(2000.0))));
      boolean var11 = var9 > this.half;
      if (var11) {
         this.resize(var9 * 1.25);
      }

      if (var7 != null || var8 != null) {
         for (int var12 = 0; var12 < 128; var12++) {
            int var13 = ORDER[this.next];
            this.next = (this.next + 1) % ORDER.length;
            if (var7 != null) {
               double var14 = this.measure(var13, var7::at);
               if (!Double.isNaN(var14)) {
                  this.dirty = this.dirty | learn(this.known, var13, (float)(var14 - this.groundY), 0.5F);
               }
            }

            if (var8 != null) {
               double var16 = this.measure(var13, var8::at);
               if (!Double.isNaN(var16)) {
                  this.dirty = this.dirty | learn(this.knownWet, var13, (float)var16, 0.01F);
               }
            }
         }
      }

      if (var11 || (float)this.pall.under() != this.filledUnder || ++this.sinceFill >= 20 && this.dirty) {
         this.fill();
      }
   }

   private static boolean learn(float[] var0, int var1, float var2, float var3) {
      if (!Float.isNaN(var0[var1]) && Math.abs(var0[var1] - var2) <= var3) {
         return false;
      } else {
         var0[var1] = var2;
         return true;
      }
   }

   private double measure(int var1, PallGround.Column var2) {
      double var3 = this.cx - this.half + (var1 % 128 + 0.25) * this.cell;
      double var5 = this.cz - this.half + (var1 / 128 + 0.25) * this.cell;
      double var7 = 0.0;
      int var9 = 0;

      for (int var10 = 0; var10 < 4; var10++) {
         double var11 = var2.at(Mth.floor(var3 + (var10 & 1) * 0.5 * this.cell), Mth.floor(var5 + (var10 >> 1) * 0.5 * this.cell));
         if (!Double.isNaN(var11)) {
            var7 += var11;
            var9++;
         }
      }

      return var9 == 0 ? Double.NaN : var7 / var9;
   }

   private void resize(double var1) {
      double var3 = Math.max(var1, 1024.0);
      double var5 = 2.0 * var3 / 128.0;
      if (this.half > 0.0) {
         this.known = this.moved(this.known, var3, var5);
         this.knownWet = this.moved(this.knownWet, var3, var5);
         this.next = 0;
      }

      this.half = var3;
      this.cell = var5;
   }

   private float[] moved(float[] var1, double var2, double var4) {
      float[] var6 = new float[16384];

      for (int var7 = 0; var7 < 128; var7++) {
         for (int var8 = 0; var8 < 128; var8++) {
            int var9 = Mth.floor((-var2 + (var8 + 0.5) * var4 + this.half) / this.cell);
            int var10 = Mth.floor((-var2 + (var7 + 0.5) * var4 + this.half) / this.cell);
            var6[var7 * 128 + var8] = var9 >= 0 && var10 >= 0 && var9 < 128 && var10 < 128 ? var1[var10 * 128 + var9] : Float.NaN;
         }
      }

      return var6;
   }

   void fill() {
      float var1 = (float)this.pall.under();
      pullPush(this.known, 0.0F);
      float var2 = Float.MAX_VALUE;
      float var3 = -Float.MAX_VALUE;

      for (int var4 = 0; var4 < 16384; var4++) {
         float var5 = V[0][var4];
         this.map[2 * var4] = var5;
         var2 = Math.min(var2, var5);
         var3 = Math.max(var3, var5);
      }

      this.lo = var2;
      this.hi = var3;
      this.nearest(this.knownWet, var1);
      float var8 = 0.0F;
      float var9 = 1.0F;

      for (int var6 = 0; var6 < 16384; var6++) {
         float var7 = Mth.clamp(this.map[2 * var6 + 1], 0.0F, 1.0F);
         this.map[2 * var6 + 1] = var7;
         var8 = Math.max(var8, var7);
         var9 = Math.min(var9, var7);
      }

      this.water = var8 > 0.001F;
      this.land = var9 < 0.999F;
      this.filledUnder = var1;
      this.version++;
      this.sinceFill = 0;
      this.dirty = false;
   }

   private static void pullPush(float[] var0, float var1) {
      int var2 = LEVELS;
      float[][] var3 = V;
      float[][] var4 = W;
      if (var3[0] == null) {
         for (int var5 = 0; var5 < var2; var5++) {
            int var6 = 128 >> var5;
            var3[var5] = new float[var6 * var6];
            var4[var5] = new float[var6 * var6];
         }
      }

      for (int var15 = 0; var15 < 16384; var15++) {
         boolean var17 = !Float.isNaN(var0[var15]);
         var3[0][var15] = var17 ? var0[var15] : 0.0F;
         var4[0][var15] = var17 ? 1.0F : 0.0F;
      }

      byte var16 = 64;

      for (int var18 = 0; var18 < 4; var18++) {
         int var7 = (var16 - 1 + (var18 >> 1)) * 128 + var16 - 1 + (var18 & 1);
         if (var4[0][var7] == 0.0F) {
            var3[0][var7] = var1;
            var4[0][var7] = 0.25F;
         }
      }

      for (int var19 = 1; var19 < var2; var19++) {
         int var21 = 128 >> var19;
         int var8 = var21 * 2;

         for (int var9 = 0; var9 < var21; var9++) {
            for (int var10 = 0; var10 < var21; var10++) {
               float var11 = 0.0F;
               float var12 = 0.0F;

               for (int var13 = 0; var13 < 4; var13++) {
                  int var14 = (2 * var9 + (var13 >> 1)) * var8 + 2 * var10 + (var13 & 1);
                  var11 += var3[var19 - 1][var14] * var4[var19 - 1][var14];
                  var12 += var4[var19 - 1][var14];
               }

               var3[var19][var9 * var21 + var10] = var12 > 0.0F ? var11 / var12 : 0.0F;
               var4[var19][var9 * var21 + var10] = var12;
            }
         }
      }

      for (int var20 = var2 - 2; var20 >= 0; var20--) {
         int var22 = 128 >> var20;

         for (int var23 = 0; var23 < var22; var23++) {
            for (int var24 = 0; var24 < var22; var24++) {
               int var25 = var23 * var22 + var24;
               float var26 = Math.min(var4[var20][var25], 1.0F);
               if (!(var26 >= 1.0F)) {
                  float var27 = bilinear(var3[var20 + 1], var22 / 2, 1, 0, (var24 + 0.5F) / 2.0F - 0.5F, (var23 + 0.5F) / 2.0F - 0.5F);
                  var3[var20][var25] = var26 * var3[var20][var25] + (1.0F - var26) * var27;
               }
            }
         }
      }
   }

   private void nearest(float[] var1, float var2) {
      short var3 = 16384;
      int[] var4 = SOURCE;
      float[] var5 = DIST;

      for (int var6 = 0; var6 < var3; var6++) {
         boolean var7 = !Float.isNaN(var1[var6]);
         var4[var6] = var7 ? var6 : 16384;
         var5[var6] = var7 ? 0.0F : distance(var6, 16384);
      }

      for (int var9 = 0; var9 < 128; var9++) {
         for (int var12 = 0; var12 < 128; var12++) {
            int var8 = var9 * 128 + var12;
            if (var12 > 0) {
               take(var8, var8 - 1);
            }

            if (var9 > 0) {
               take(var8, var8 - 128);
               if (var12 > 0) {
                  take(var8, var8 - 128 - 1);
               }

               if (var12 < 127) {
                  take(var8, var8 - 128 + 1);
               }
            }
         }

         for (int var13 = 126; var13 >= 0; var13--) {
            take(var9 * 128 + var13, var9 * 128 + var13 + 1);
         }
      }

      for (int var10 = 127; var10 >= 0; var10--) {
         for (int var14 = 127; var14 >= 0; var14--) {
            int var16 = var10 * 128 + var14;
            if (var14 < 127) {
               take(var16, var16 + 1);
            }

            if (var10 < 127) {
               take(var16, var16 + 128);
               if (var14 > 0) {
                  take(var16, var16 + 128 - 1);
               }

               if (var14 < 127) {
                  take(var16, var16 + 128 + 1);
               }
            }
         }

         for (int var15 = 1; var15 < 128; var15++) {
            take(var10 * 128 + var15, var10 * 128 + var15 - 1);
         }
      }

      for (int var11 = 0; var11 < var3; var11++) {
         this.map[2 * var11 + 1] = var4[var11] == 16384 ? var2 : var1[var4[var11]];
      }
   }

   private static void take(int var0, int var1) {
      int var2 = SOURCE[var1];
      if (var2 != SOURCE[var0]) {
         float var3 = distance(var0, var2);
         if (var3 < DIST[var0]) {
            DIST[var0] = var3;
            SOURCE[var0] = var2;
         }
      }
   }

   private static float distance(int var0, int var1) {
      float var2 = var0 % 128 + 0.5F;
      float var3 = var0 / 128 + 0.5F;
      float var4 = var1 == 16384 ? 64.0F : var1 % 128 + 0.5F;
      float var5 = var1 == 16384 ? 64.0F : var1 / 128 + 0.5F;
      return (var2 - var4) * (var2 - var4) + (var3 - var5) * (var3 - var5);
   }

   private static float bilinear(float[] var0, int var1, int var2, int var3, float var4, float var5) {
      if (var1 == 1) {
         return var0[var3];
      } else {
         var4 = Mth.clamp(var4, 0.0F, var1 - 1);
         var5 = Mth.clamp(var5, 0.0F, var1 - 1);
         int var6 = Math.min((int)var4, var1 - 2);
         int var7 = Math.min((int)var5, var1 - 2);
         float var8 = var4 - var6;
         float var9 = var5 - var7;
         float var10 = var0[(var7 * var1 + var6) * var2 + var3];
         float var11 = var0[(var7 * var1 + var6 + 1) * var2 + var3];
         float var12 = var0[((var7 + 1) * var1 + var6) * var2 + var3];
         float var13 = var0[((var7 + 1) * var1 + var6 + 1) * var2 + var3];
         float var14 = var10 + (var11 - var10) * var8;
         float var15 = var12 + (var13 - var12) * var8;
         return var14 + (var15 - var14) * var9;
      }
   }

   double at(double var1, double var3) {
      return bilinear(this.map, 128, 2, 0, (float)((var1 - this.cx + this.half) / this.cell - 0.5), (float)((var3 - this.cz + this.half) / this.cell - 0.5));
   }

   double water(double var1, double var3) {
      return bilinear(this.map, 128, 2, 1, (float)((var1 - this.cx + this.half) / this.cell - 0.5), (float)((var3 - this.cz + this.half) / this.cell - 0.5));
   }

   double waterShare() {
      double var1 = 0.0;

      for (int var3 = 0; var3 < 16384; var3++) {
         var1 += this.map[2 * var3 + 1];
      }

      return var1 / 16384.0;
   }

   float low() {
      return this.lo;
   }

   float high() {
      return this.hi;
   }

   void frame(PallPass.Ground var1) {
      var1.params.set((float)this.half, this.lo, this.hi, (float)this.cell);
      var1.map = this.map;
      var1.side = 128;
      var1.source = this;
      var1.version = this.version;
   }

   @FunctionalInterface
   private interface Column {
      double at(int var1, int var2);
   }
}
