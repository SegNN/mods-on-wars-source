package com.flpv.inbound.client.fx.smoke;

import com.flpv.inbound.nuclear.model.DustModel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

public final class SmokeGrid {
   private static final SmokePreparation VOLUME_PREPARATION = new SmokePreparation(true);
   public static final int N = 64;
   public static final int CASCADES = 8;
   public static final float[] CELL = new float[]{1.0F, 2.0F, 4.0F, 8.0F, 16.0F, 64.0F, 256.0F, 1024.0F};
   public static final float SPAN = 4.0F;
   public static final float REACH = 3.0F;
   public static final int MAX_BLOBS = 1024;
   public static final int BLOB_ROWS = 4;
   static final int VERTICES = 12;
   public static final float AIR_K = 288.15F;
   public static final float SOOT_W;
   public static final float SOOT_G = 0.33333334F;
   public static final float DUST_G = 0.375F;
   public static final float DROP_W;
   public static final float DROP_G = 0.45945945F;
   public static final double SOOT_K;
   public static final double DROP_K;
   private static final List<SmokeGrid.Source> SOURCES = new ArrayList<>();
   private static final SmokePreparation PREPARATION = new SmokePreparation();
   private static final Set<SmokeGrid.Source> IN_GRID = Collections.newSetFromMap(new IdentityHashMap<>());
   private static final SmokeGrid.Frame FRAME = new SmokeGrid.Frame();
   private static long ticks;
   private static boolean enabled;
   private static boolean drawn = true;
   static final double DUST_F = 0.36;
   private static final IdentityHashMap<SmokeGrid.Source, SmokeClusters> SOURCE_CLUSTERS = new IdentityHashMap<>();
   private static final SmokeClusters FRAME_CLUSTERS = new SmokeClusters(512);
   private static double frameX;
   private static double frameY;
   private static double frameZ;
   public static final double LINE_POINT = 0.05;

   private SmokeGrid() {
   }

   public static void enable(boolean var0) {
      enabled = var0;
   }

   public static boolean on() {
      return enabled && drawn;
   }

   public static void drawn(boolean var0) {
      drawn = var0;
   }

   public static double volumeShare(double var0, double var2, double var4) {
      double var6 = 32.0 * CELL[7];
      double var8 = Math.max(Math.abs(var0), Math.max(Math.abs(var2), Math.abs(var4)));
      double var10 = Math.max(0.0, Math.min(1.0, (var8 - 0.55 * var6) / (0.2 * var6)));
      return 1.0 - var10 * var10 * (3.0 - 2.0 * var10);
   }

   public static void add(SmokeGrid.Source var0) {
      SOURCES.add(var0);
   }

   public static double seconds(float var0) {
      return ((float)ticks + var0) / 20.0;
   }

   public static void tick() {
      ticks++;
      SOURCES.removeIf(SmokeGrid.Source::ended);
      IN_GRID.removeIf(SmokeGrid.Source::ended);
   }

   public static void reset() {
      SOURCES.clear();
      PREPARATION.reset();
      VOLUME_PREPARATION.reset();
      SOURCE_CLUSTERS.clear();
      FRAME_CLUSTERS.clear();
      IN_GRID.clear();
      FRAME.count = 0;
   }

   public static int sources() {
      return SOURCES.size();
   }

   public static double dustK(float var0, float var1, float var2) {
      double var3 = (var0 + var1 + var2) / 3.0;
      double var5 = var3 / (0.64 + 0.36 * var3);
      return DustModel.K_MIX * (1.0 - var5 * 0.36);
   }

   public static float dustAlbedo(float var0) {
      double var1 = Math.pow(Math.max(var0, 0.0F), 2.2);
      double var3 = (1.0 - var1) / (1.0 + var1);
      double var5 = var3 * var3;
      return (float)((1.0 - var5) / (1.0 - DUST_G * var5));
   }

   public static SmokeGrid.Frame frame(double var0, double var2, double var4, double var6) {
      SmokeGrid.Frame var8 = FRAME;
      build(SOURCES, var8, var0, var2, var4, var6);
      return var8;
   }

   public static void quads(Predicate<SmokeGrid.Source> var0) {
      Iterator var1 = SOURCES.iterator();

      while (var1.hasNext()) {
         SmokeGrid.Source var2 = (SmokeGrid.Source)var1.next();
         if ((!on() || !var2.volume() && !IN_GRID.contains(var2)) && !var0.test(var2)) {
            IN_GRID.remove(var2);
            var1.remove();
         }
      }
   }

   public static void quads(double var0, double var2, double var4, double var6, Predicate<SmokeBounds> var8, SmokePreparation.Draw var9) {
      Set var10 = Collections.newSetFromMap(new IdentityHashMap());
      if (on()) {
         for (SmokeGrid.Source var12 : SOURCES) {
            if (var12.volume() || IN_GRID.contains(var12)) {
               var10.add(var12);
            }
         }
      }

      PREPARATION.draw(SOURCES, var10, var0, var2, var4, var6, var8, var9);
   }

   public static double eyeX() {
      return frameX;
   }

   public static double eyeY() {
      return frameY;
   }

   public static double eyeZ() {
      return frameZ;
   }

   static void build(List<SmokeGrid.Source> var0, SmokeGrid.Frame var1, double var2, double var4, double var6, double var8) {
      frameX = var2;
      frameY = var4;
      frameZ = var6;
      var1.count = 0;
      Arrays.fill(var1.min, Float.MAX_VALUE);
      Arrays.fill(var1.max, -Float.MAX_VALUE);
      Arrays.fill(var1.boxLo, Float.MAX_VALUE);
      Arrays.fill(var1.boxHi, -Float.MAX_VALUE);
      double[] var10 = new double[24];

      for (int var11 = 0; var11 < 8; var11++) {
         double var12 = CELL[var11];
         var10[3 * var11] = Math.floor(var2 / var12 - 32.0) * var12;
         var10[3 * var11 + 1] = Math.floor(var4 / var12 - 32.0) * var12;
         var10[3 * var11 + 2] = Math.floor(var6 / var12 - 32.0) * var12;
         var1.corner[4 * var11] = (float)(var10[3 * var11] - var2);
         var1.corner[4 * var11 + 1] = (float)(var10[3 * var11 + 1] - var4);
         var1.corner[4 * var11 + 2] = (float)(var10[3 * var11 + 2] - var6);
         var1.corner[4 * var11 + 3] = (float)var12;
      }

      IdentityHashMap<SmokeGrid.Source, Integer> var19 = new IdentityHashMap<>();
      ArrayList<SmokeGrid.Source> var20 = new ArrayList<>();
      boolean[] var13 = new boolean[var0.size()];

      for (int var14 = 0; var14 < var0.size(); var14++) {
         SmokeGrid.Source var15 = (SmokeGrid.Source)var0.get(var14);
         if (var15.volume()) {
            var19.put(var15, var14);
            var20.add(var15);
         }
      }

      VOLUME_PREPARATION.draw(var20, Set.of(), var8, var2, var4, var6, var0x -> true, (var2x, var3) -> {
         SmokeClusters var5 = SOURCE_CLUSTERS.computeIfAbsent(var2x, var0xx -> new SmokeClusters(64));
         var5.clear();
         var13[var19.get(var2x)] = true;
         return var5;
      });
      FRAME_CLUSTERS.clear();

      for (int var21 = 0; var21 < var0.size(); var21++) {
         SmokeGrid.Source var23 = (SmokeGrid.Source)var0.get(var21);
         var23.placed(var13[var21]);
         if (var13[var21]) {
            IN_GRID.add(var23);
            SmokeClusters var16 = SOURCE_CLUSTERS.get(var23);

            for (int var17 = 0; var17 < var16.count; var17++) {
               int var18 = var17 * 16;
               if (cascade(var10, var16.data, var18) >= 0) {
                  FRAME_CLUSTERS.add(var16.data, var18);
               }
            }
         } else {
            IN_GRID.remove(var23);
         }
      }

      double[] var22 = FRAME_CLUSTERS.data;

      for (int var24 = 0; var24 < FRAME_CLUSTERS.count; var24++) {
         int var25 = var24 * 16;
         put(
            var1,
            var10,
            var2,
            var4,
            var6,
            var22[var25],
            var22[var25 + 1],
            var22[var25 + 2],
            var22[var25 + 13],
            var22[var25 + 14],
            var22[var25 + 15],
            var22[var25 + 3],
            var22[var25 + 4],
            var22[var25 + 5],
            var22[var25 + 6],
            var22[var25 + 7],
            (float)var22[var25 + 8],
            (float)var22[var25 + 9],
            (float)var22[var25 + 10],
            var22[var25 + 11],
            var22[var25 + 12]
         );
      }

      var0.removeIf(var1x -> var1x.volume() && !var20.contains(var1x));
      SOURCE_CLUSTERS.keySet().removeIf(var1x -> !var0.contains(var1x));
      layers(var1);
   }

   private static int cascade(double[] var0, double[] var1, int var2) {
      return cascade(var0, var1[var2], var1[var2 + 1], var1[var2 + 2], var1[var2 + 13], var1[var2 + 14], var1[var2 + 15], var1[var2 + 3], var1[var2 + 4]);
   }

   private static int cascade(double[] var0, double var1, double var3, double var5, double var7, double var9, double var11, double var13, double var15) {
      var7 = Math.abs(var7);
      var9 = Math.abs(var9);
      var11 = Math.abs(var11);

      for (int var17 = 0; var17 < 8; var17++) {
         double var18 = CELL[var17];
         double var20 = 0.5 * var18;
         double var22 = Math.sqrt(var13 * var13 + var20 * var20);
         double var24 = Math.sqrt(var15 * var15 + var20 * var20);
         double var26 = 64.0 * var18;
         if (var17 == 7) {
            boolean var38 = var1 >= var0[3 * var17]
               && var1 < var0[3 * var17] + var26
               && var5 >= var0[3 * var17 + 2]
               && var5 < var0[3 * var17 + 2] + var26
               && var3 >= var0[3 * var17 + 1]
               && var3 < var0[3 * var17 + 1] + var26;
            return var38 ? var17 : -1;
         }

         double var28 = 3.0 * var22 + var7;
         double var30 = 3.0 * var24 + var9;
         double var32 = 3.0 * var22 + var11;
         boolean var34 = var1 - var28 >= var0[3 * var17]
            && var1 + var28 <= var0[3 * var17] + var26
            && var5 - var32 >= var0[3 * var17 + 2]
            && var5 + var32 <= var0[3 * var17 + 2] + var26
            && var3 - var30 >= var0[3 * var17 + 1]
            && var3 + var30 <= var0[3 * var17 + 1] + var26;
         if (var34 && Math.max(var22, var24) <= 4.0 * var18) {
            return var17;
         }
      }

      return -1;
   }

   public static void corners(double var0, double var2, double var4, double[] var6) {
      for (int var7 = 0; var7 < 8; var7++) {
         double var8 = CELL[var7];
         var6[3 * var7] = Math.floor(var0 / var8 - 32.0) * var8;
         var6[3 * var7 + 1] = Math.floor(var2 / var8 - 32.0) * var8;
         var6[3 * var7 + 2] = Math.floor(var4 / var8 - 32.0) * var8;
      }
   }

   public static float cellFor(double[] var0, double var1, double var3, double var5, double var7, double var9, double var11, double var13, double var15) {
      int var17 = cascade(var0, var1, var3, var5, var7, var9, var11, var13, var15);
      return var17 < 0 ? 0.0F : CELL[var17];
   }

   public static double resolved(double var0, double var2) {
      if (var2 <= 0.0) {
         return 0.0;
      } else {
         double var4 = Math.max(0.0, Math.min(1.0, (var0 / var2 - 0.5) / 0.5));
         return var4 * var4 * (3.0 - 2.0 * var4);
      }
   }

   public static double line(double var0, double var2) {
      return var0 < 0.05
         ? Math.exp(-0.5 * var2 * var2)
         : Math.sqrt(Math.PI / 2) / (2.0 * var0) * Math.max(0.0, erf((var0 - var2) / Math.sqrt(2.0)) + erf((var0 + var2) / Math.sqrt(2.0)));
   }

   public static double erf(double var0) {
      double var2 = Math.abs(var0);
      double var4 = 1.0 / (1.0 + 0.3275911 * var2);
      double var6 = 1.0
         - ((((1.061405429 * var4 - 1.453152027) * var4 + 1.421413741) * var4 - 0.284496736) * var4 + 0.254829592) * var4 * Math.exp(-var2 * var2);
      return Math.signum(var0) * var6;
   }

   private static void put(
      SmokeGrid.Frame var0,
      double[] var1,
      double var2,
      double var4,
      double var6,
      double var8,
      double var10,
      double var12,
      double var14,
      double var16,
      double var18,
      double var20,
      double var22,
      double var24,
      double var26,
      double var28,
      float var30,
      float var31,
      float var32,
      double var33,
      double var35
   ) {
      int var37 = cascade(var1, var8, var10, var12, var14, var16, var18, var20, var22);
      if (var37 >= 0) {
         double var38 = 0.0;
         if (var37 < 7) {
            double var40 = CELL[var37];
            double var42 = var40 * 0.5;
            double var44 = Math.sqrt(var20 * var20 + var42 * var42);
            double var46 = Math.sqrt(var22 * var22 + var42 * var42);
            double var48 = 64.0 * var40;
            double var50 = Math.min(
                  var48 * 0.5 - Math.abs(var8 - var2) - 3.0 * var44 - Math.abs(var14),
                  Math.min(
                     var48 * 0.5 - Math.abs(var10 - var4) - 3.0 * var46 - Math.abs(var16), var48 * 0.5 - Math.abs(var12 - var6) - 3.0 * var44 - Math.abs(var18)
                  )
               )
               - var40;
            double var52 = 1.0 - var50 / Math.max(8.0 * var40, 3.0 * Math.max(var44, var46));
            double var54 = (Math.max(var44, var46) / (4.0 * var40) - 0.75) / 0.25;
            var38 = Math.max(0.0, Math.min(1.0, Math.max(var52, var54)));
            var38 = var38 * var38 * (3.0 - 2.0 * var38);
         }

         putCascade(
            var0,
            var1,
            var2,
            var4,
            var6,
            var37,
            var8,
            var10,
            var12,
            var14,
            var16,
            var18,
            var20,
            var22,
            var24 * (1.0 - var38),
            var26 * (1.0 - var38),
            var28 * (1.0 - var38),
            var30,
            var31,
            var32,
            var33,
            var35
         );
         if (var38 > 0.0) {
            putCascade(
               var0,
               var1,
               var2,
               var4,
               var6,
               var37 + 1,
               var8,
               var10,
               var12,
               var14,
               var16,
               var18,
               var20,
               var22,
               var24 * var38,
               var26 * var38,
               var28 * var38,
               var30,
               var31,
               var32,
               var33,
               var35
            );
         }
      }
   }

   private static void putCascade(
      SmokeGrid.Frame var0,
      double[] var1,
      double var2,
      double var4,
      double var6,
      int var8,
      double var9,
      double var11,
      double var13,
      double var15,
      double var17,
      double var19,
      double var21,
      double var23,
      double var25,
      double var27,
      double var29,
      float var31,
      float var32,
      float var33,
      double var34,
      double var36
   ) {
      if (var0.count < 1024 && !(var25 + var27 + var29 <= 0.0)) {
         double var38 = 0.5 * CELL[var8];
         double var40 = Math.sqrt(var21 * var21 + var38 * var38);
         double var42 = Math.sqrt(var23 * var23 + var38 * var38);
         int var44 = var0.count++;
         var0.cascade[var44] = var8;
         double var45 = 1.0 / (Math.pow(Math.PI * 2, 1.5) * var40 * var40 * var42);
         float[] var47 = var0.blobs;
         set(var47, 0, var44, (float)(var9 - var2), (float)(var11 - var4), (float)(var13 - var6), (float)var40);
         set(
            var47,
            1,
            var44,
            (float)var42,
            (float)(SOOT_K * var25 * var45),
            (float)(dustK(var31, var32, var33) * var27 * var45),
            (float)(DROP_K * var29 * var45)
         );
         set(var47, 2, var44, var31, var32, var33, (float)var15);
         set(var47, 3, var44, (float)(Math.max(0.0, var34 - 288.15F) / 1000.0), (float)var36, (float)var17, (float)var19);
         float var48 = (float)(3.0 * var40 + Math.abs(var15));
         float var49 = (float)(3.0 * var42 + Math.abs(var17));
         float var50 = (float)(3.0 * var40 + Math.abs(var19));
         float var51 = (float)(var9 - var2);
         float var52 = (float)(var11 - var4);
         float var53 = (float)(var13 - var6);
         var0.min[0] = Math.min(var0.min[0], var51 - var48);
         var0.min[1] = Math.min(var0.min[1], var52 - var49);
         var0.min[2] = Math.min(var0.min[2], var53 - var50);
         var0.max[0] = Math.max(var0.max[0], var51 + var48);
         var0.max[1] = Math.max(var0.max[1], var52 + var49);
         var0.max[2] = Math.max(var0.max[2], var53 + var50);
         double var54 = 64.0F * CELL[var8];
         double[] var56 = new double[]{var9 - var48, var11 - var49, var13 - var50};
         double[] var57 = new double[]{var9 + var48, var11 + var49, var13 + var50};
         double[] var58 = new double[]{var2, var4, var6};

         for (int var59 = 0; var59 < 3; var59++) {
            double var60 = var1[3 * var8 + var59];
            var0.boxLo[3 * var8 + var59] = Math.min(var0.boxLo[3 * var8 + var59], (float)(Math.max(var56[var59], var60) - var58[var59]));
            var0.boxHi[3 * var8 + var59] = Math.max(var0.boxHi[3 * var8 + var59], (float)(Math.min(var57[var59], var60 + var54) - var58[var59]));
         }
      }
   }

   public static boolean occupied(SmokeGrid.Frame var0, int var1) {
      return var0.boxLo[3 * var1] <= var0.boxHi[3 * var1];
   }

   private static void set(float[] var0, int var1, int var2, float var3, float var4, float var5, float var6) {
      int var7 = (var1 * 1024 + var2) * 4;
      var0[var7] = var3;
      var0[var7 + 1] = var4;
      var0[var7 + 2] = var5;
      var0[var7 + 3] = var6;
   }

   static void layers(SmokeGrid.Frame var0) {
      short var1 = 512;
      int[] var2 = new int[var1];
      int[] var3 = new int[var0.count];
      int[] var4 = new int[var0.count];

      for (int var5 = 0; var5 < var0.count; var5++) {
         int var6 = var0.cascade[var5];
         float var7 = var0.corner[4 * var6 + 3];
         float var8 = var0.blobs[var5 * 4 + 1];
         float var9 = var0.blobs[(1024 + var5) * 4];
         float var10 = Math.abs(var0.blobs[(3072 + var5) * 4 + 2]);
         var3[var5] = Math.max(0, (int)Math.floor((var8 - 3.0F * var9 - var10 - var0.corner[4 * var6 + 1]) / var7));
         var4[var5] = Math.min(63, (int)Math.floor((var8 + 3.0F * var9 + var10 - var0.corner[4 * var6 + 1]) / var7));

         for (int var11 = var3[var5]; var11 <= var4[var5]; var11++) {
            var2[var6 * 64 + var11]++;
         }
      }

      int var26 = 0;

      for (int var27 = 0; var27 < var1; var27++) {
         var0.layerStart[var27] = var26;
         var26 += var2[var27] * 12;
      }

      var0.layerStart[var1] = var26;
      if (var0.vertices.length < var26 * 3) {
         var0.vertices = new float[Math.max(var26 * 3, var0.vertices.length * 2)];
      }

      int[] var28 = new int[var1];

      for (int var29 = 0; var29 < var1; var29++) {
         var28[var29] = var0.layerStart[var29];
      }

      for (int var30 = 0; var30 < var0.count; var30++) {
         int var31 = var0.cascade[var30];
         float var32 = var0.corner[4 * var31 + 3];
         float var33 = var0.blobs[var30 * 4];
         float var34 = var0.blobs[var30 * 4 + 2];
         float var12 = var0.blobs[var30 * 4 + 3];
         float var13 = Math.abs(var0.blobs[(2048 + var30) * 4 + 3]);
         float var14 = Math.abs(var0.blobs[(3072 + var30) * 4 + 3]);
         float var15 = clampCell((var33 - 3.0F * var12 - var13 - var0.corner[4 * var31]) / var32);
         float var16 = clampCell((var33 + 3.0F * var12 + var13 - var0.corner[4 * var31]) / var32 + 1.0F);
         float var17 = clampCell((var34 - 3.0F * var12 - var14 - var0.corner[4 * var31 + 2]) / var32);
         float var18 = clampCell((var34 + 3.0F * var12 + var14 - var0.corner[4 * var31 + 2]) / var32 + 1.0F);
         if (!(var16 <= var15) && !(var18 <= var17)) {
            for (int var19 = var3[var30]; var19 <= var4[var30]; var19++) {
               int var20 = var31 * 64 + var19;

               for (int var21 = 0; var21 < 2; var21++) {
                  float var22 = (var21 * 64 + var15) / 64.0F - 1.0F;
                  float var23 = (var21 * 64 + var16) / 64.0F - 1.0F;
                  float var24 = var17 / 64.0F * 2.0F - 1.0F;
                  float var25 = var18 / 64.0F * 2.0F - 1.0F;
                  var28[var20] = quad(var0.vertices, var28[var20], var22, var24, var23, var25, var30);
               }
            }
         }
      }
   }

   private static float clampCell(float var0) {
      return Math.max(0.0F, Math.min(64.0F, (float)Math.floor(var0)));
   }

   private static int quad(float[] var0, int var1, float var2, float var3, float var4, float var5, int var6) {
      var1 = vertex(var0, var1, var2, var3, var6);
      var1 = vertex(var0, var1, var4, var3, var6);
      var1 = vertex(var0, var1, var4, var5, var6);
      var1 = vertex(var0, var1, var2, var3, var6);
      var1 = vertex(var0, var1, var4, var5, var6);
      return vertex(var0, var1, var2, var5, var6);
   }

   private static int vertex(float[] var0, int var1, float var2, float var3, int var4) {
      var0[3 * var1] = var2;
      var0[3 * var1 + 1] = var3;
      var0[3 * var1 + 2] = var4;
      return var1 + 1;
   }

   static {
      double var0 = 0.25;
      SOOT_W = (float)((1.0 - var0) * 0.25 / (1.0 - var0 * 0.25));
      SOOT_K = 10000.0 * (1.0 - 0.25 * var0);
      double var2 = 0.7224999999999999;
      double var4 = 0.9999;
      DROP_W = (float)((1.0 - var2) * var4 / (1.0 - var2 * var4));
      DROP_K = 600.0 * (1.0 - var4 * var2);
   }

   public static final class Frame {
      public final float[] blobs = new float[16384];
      public int count;
      final int[] cascade = new int[1024];
      public final float[] corner = new float[32];
      public final float[] min = new float[3];
      public final float[] max = new float[3];
      public final float[] boxLo = new float[24];
      public final float[] boxHi = new float[24];
      public float[] vertices = new float[12288];
      public final int[] layerStart = new int[513];

      public boolean empty() {
         return this.count == 0;
      }
   }

   public static enum Look {
      SMOKE,
      EJECTA,
      CRUSH,
      AIRBURST;
   }

   public interface Sink {
      default void look(SmokeGrid.Look var1, double var2) {
      }

      void segment(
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
         float var23,
         float var24,
         float var25,
         double var26,
         double var28
      );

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
         double var23,
         double var25,
         double var27,
         float var29,
         float var30,
         float var31,
         double var32,
         double var34,
         double var36
      ) {
         double var38 = 0.5 * (var15 - var1);
         double var40 = 0.5 * (var17 - var3);
         double var42 = 0.5 * (var19 - var5);
         double var44 = 2.0 * Math.sqrt(var38 * var38 + var40 * var40 + var42 * var42);
         if (!(var11 + var25 + var13 + var27 <= 0.0)) {
            this.segment(
               var1 + var38,
               var3 + var40,
               var5 + var42,
               var38,
               var40,
               var42,
               0.5 * (var7 + var21),
               0.5 * (var9 + var23),
               0.5 * (var11 + var25) * var44,
               0.5 * (var13 + var27) * var44,
               0.0,
               var29,
               var30,
               var31,
               var32,
               var34
            );
         }
      }

      default void blob(
         double var1,
         double var3,
         double var5,
         double var7,
         double var9,
         double var11,
         double var13,
         double var15,
         float var17,
         float var18,
         float var19,
         double var20,
         double var22
      ) {
         this.segment(var1, var3, var5, 0.0, 0.0, 0.0, var7, var9, var11, var13, var15, var17, var18, var19, var20, var22);
      }
   }

   public interface Source {
      boolean emit(double var1, SmokeGrid.Sink var3);

      default boolean bounds(double var1, SmokeBounds var3) {
         return false;
      }

      default double age(double var1) {
         return Double.POSITIVE_INFINITY;
      }

      default void maintain(double var1) {
      }

      default boolean budgeted() {
         return false;
      }

      default boolean volume() {
         return false;
      }

      default boolean sprayClubs() {
         return false;
      }

      default boolean sprayClubs(double var1) {
         return this.sprayClubs();
      }

      default boolean drawsGlow() {
         return false;
      }

      default long seed() {
         return 0L;
      }

      default double puffGrowth(double var1) {
         return 2.0;
      }

      default double visible(double var1, double var3) {
         return 1.0;
      }

      default void visibility(double[] var1, int var2) {
      }

      default double visible(double var1, double var3, double[] var5, int var6) {
         return this.visible(var1, var3);
      }

      default void placed(boolean var1) {
      }

      default boolean ended() {
         return false;
      }
   }
}
