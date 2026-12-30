package com.flpv.inbound.client.fx;

import com.flpv.inbound.client.fx.smoke.SmokeGrid;
import com.flpv.inbound.nuclear.model.BlastLitter;
import com.flpv.inbound.nuclear.model.BlastModel;
import com.flpv.inbound.nuclear.model.ChemicalFront;
import com.flpv.inbound.nuclear.model.DustModel;
import com.flpv.inbound.util.Air;
import com.flpv.inbound.util.Stability;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class FrontDust implements SmokeGrid.Source {
   static final double STEP = 5.6;
   static final double SPREAD = 0.6;
   static final int PATCHES = 400;
   static final int ALL_PATCHES = 800;
   private static final List<FrontDust> LIVE = new ArrayList<>();
   static final int LEVELS = 24;
   static final double FAINTEST = 0.004;
   static final double HEIGHT = 1.3;
   static final double COLUMN_TAU = 0.5;
   static final double EDGE_TAU = 0.8;
   static final float SHOWN_R = 0.72F;
   static final float SHOWN_G = 0.65F;
   static final float SHOWN_B = 0.54F;
   static final float ALBEDO_R = SmokeGrid.dustAlbedo(0.72F);
   static final float ALBEDO_G = SmokeGrid.dustAlbedo(0.65F);
   static final float ALBEDO_B = SmokeGrid.dustAlbedo(0.54F);
   @Nullable
   private final ClientLevel level;
   private final long born;
   private final ChemicalFront front;
   private final double cx;
   private final double cy;
   private final double cz;
   private final FrontDust.Patch[] patches;
   private final int[] ring;
   private final int[] spokes;
   private final double[] radius;
   private final double dr;
   private int thinned;
   private FrontDust.Patch[] shown;
   private double end;
   private final int[] groupCount = new int[26];

   @Override
   public boolean volume() {
      return true;
   }

   private FrontDust(
      @Nullable ClientLevel var1,
      ChemicalFront var2,
      Vec3 var3,
      long var4,
      List<FrontDust.Patch> var6,
      List<Integer> var7,
      int[] var8,
      double[] var9,
      double var10
   ) {
      this.front = var2;
      this.level = var1;
      this.born = var4;
      this.cx = var3.x;
      this.cy = var3.y;
      this.cz = var3.z;
      this.patches = var6.toArray(FrontDust.Patch[]::new);
      this.ring = var7.stream().mapToInt(Integer::intValue).toArray();
      this.spokes = var8;
      this.radius = var9;
      this.dr = var10;
      Arrays.fill(this.groupCount, -1);
      this.show(this.patches);
   }

   static void spawn(ClientLevel var0, Vec3 var1, ChemicalFront var2, double var3, double var5, double var7) {
      MutableBlockPos var9 = new MutableBlockPos();
      FrontDust var10 = layout(var0, var1, var2, var3, var5, var7, ClientAir.now(), (var2x, var3x) -> {
         LevelChunk var4 = var0.getChunkSource().getChunk(var2x >> 4, var3x >> 4, false);
         if (var4 == null) {
            return null;
         } else {
            int var5x = var4.getHeight(Types.MOTION_BLOCKING, var2x & 15, var3x & 15);
            BlockState var6 = var4.getBlockState(var9.set(var2x, var5x, var3x));
            boolean var7x = var6.is(BlockTags.LEAVES);
            return !var7x && !var6.is(Blocks.GRASS_BLOCK) ? null : new FrontDust.Cover(var5x, var7x);
         }
      }, BlastTime.ticks());
      if (var10 != null) {
         Vec3 var11 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
         LIVE.removeIf(FrontDust::ended);
         share(LIVE, var10, BlastTime.ticks(), var11);
         SmokeGrid.add(var10);
      }
   }

   @Nullable
   static FrontDust layout(
      @Nullable ClientLevel var0, Vec3 var1, ChemicalFront var2, double var3, double var5, double var7, Air var9, FrontDust.Ground var10, long var11
   ) {
      ArrayList var13 = new ArrayList();
      ArrayList var14 = new ArrayList();
      int var15 = rings(var3, var5);
      double var16 = (var5 - var3) / var15;
      double var18 = arc(var3, var5);
      int[] var20 = new int[var15];
      double[] var21 = new double[var15];

      for (int var22 = 0; var22 < var15; var22++) {
         double var23 = var3 + var16 * (var22 + 0.5);
         int var25 = spokes(var23, var18);
         var20[var22] = var25;
         var21[var22] = var23;

         for (int var26 = 0; var26 < var25; var26++) {
            double var27 = (Math.PI * 2) * (var26 + 0.5 * (var22 % 2)) / var25;
            double var29 = var1.x + var23 * Math.cos(var27);
            double var31 = var1.z + var23 * Math.sin(var27);
            FrontDust.Cover var33 = var10.at(Mth.floor(var29), Mth.floor(var31));
            if (var33 != null) {
               double var34 = var33.top() + 1.05;
               double var36 = Math.sqrt(var23 * var23 + (var34 - var1.y) * (var34 - var1.y));
               double var38 = !var33.leaves() && !(var34 > var1.y - Math.max(0.0, var7) + 2.0) ? FrontLitter.along(var23, Math.hypot(var23, var7)) : 1.0;
               double var40 = BlastLitter.friction(var2.kpa(var36), var38);
               if (BlastLitter.tearsCover(var2.kpa(var36), var38)) {
                  double var42 = Math.min(1.0, var40 / DustModel.Surface.COVERED.threshold() - 1.0);
                  var13.add(
                     new FrontDust.Patch(
                        var29,
                        var34,
                        var31,
                        var36,
                        var2.arrivalSeconds(var36),
                        BlastModel.chemicalPhaseSeconds(var36, var2.tntKg, var2.surface),
                        0.6 * Math.max(var16, (Math.PI * 2) * var23 / var25),
                        (Math.PI * 2) * var23 * var16 / var25,
                        var42,
                        var9.windX(var34 + 0.65),
                        var9.windZ(var34 + 0.65),
                        var9.stability()
                     )
                  );
                  var14.add(var22);
               }
            }
         }
      }

      return var13.isEmpty() ? null : new FrontDust(var0, var2, var1, var11, var13, var14, var20, var21, var16);
   }

   static double envelope(double var0, double var2) {
      return !(var0 <= 0.0) && !(var2 <= 0.0)
         ? DustModel.lifted(var0 / var2) * Math.exp(-BlastLitter.COVER_DUST_SETTLE * Math.max(0.0, var0 - var2) / 1.3)
         : 0.0;
   }

   static int rings(double var0, double var2) {
      double var4 = Math.max(5.6, Math.sqrt(Math.PI * (var2 * var2 - var0 * var0) / 400.0));
      return Math.max(1, (int)Math.ceil((var2 - var0) / var4));
   }

   static double arc(double var0, double var2) {
      int var4 = rings(var0, var2);
      double var5 = (var2 - var0) / var4;
      return Math.max(5.6, Math.PI * (var2 * var2 - var0 * var0) / (var5 * Math.max(1, 400 - var4)));
   }

   static void share(List<FrontDust> var0, FrontDust var1, long var2, Vec3 var4) {
      var0.add(var1);

      while (true) {
         int var5 = 0;

         for (FrontDust var7 : var0) {
            var5 += var7.visible(var2);
         }

         if (var5 <= 800) {
            return;
         }

         double var13 = 800.0 / var0.size();
         FrontDust var8 = null;
         boolean var9 = false;

         for (FrontDust var11 : var0) {
            if (var11.canThin()) {
               boolean var12 = var11.visible(var2) > var13;
               if (var8 == null
                  || var12 && !var9
                  || var12 == var9 && (var11.born < var8.born || var11.born == var8.born && var11.distanceSqr(var4) > var8.distanceSqr(var4))) {
                  var8 = var11;
                  var9 = var12;
               }
            }
         }

         if (var8 == null) {
            var1.show(new FrontDust.Patch[var1.patches.length]);
            return;
         }

         var8.thin();
      }
   }

   int visible(long var1) {
      double var3 = BlastTime.seconds(var1, this.born, 0.0);
      int var5 = 0;

      for (FrontDust.Patch var9 : this.shown) {
         if (var9 != null && var9.until > var3) {
            var5++;
         }
      }

      return var5;
   }

   FrontDust.Patch[] shown() {
      return this.shown;
   }

   private double distanceSqr(Vec3 var1) {
      return (this.cx - var1.x) * (this.cx - var1.x)
         + (this.cy - var1.y) * (this.cy - var1.y)
         + (this.cz - var1.z) * (this.cz - var1.z);
   }

   boolean canThin() {
      return this.thinned < 24 && this.groups(this.thinned + 1) < this.groups(this.thinned);
   }

   void thin() {
      this.thinned++;
      this.show(this.aggregate(this.thinned));
   }

   private void show(FrontDust.Patch[] var1) {
      this.shown = var1;
      double var2 = 0.0;

      for (FrontDust.Patch var7 : var1) {
         if (var7 != null) {
            var2 = Math.max(var2, var7.until);
         }
      }

      this.end = var2;
   }

   private static int arcStride(int var0) {
      return 1 << (var0 + 1) / 2;
   }

   private static int ringStride(int var0) {
      return 1 << var0 / 2;
   }

   private static int arcMost(int var0) {
      return Integer.highestOneBit(Math.max(1, var0 / 3));
   }

   private long group(int var1, int var2) {
      int var3 = ringStride(var2);
      int var4 = this.ring[var1] / var3 * var3;
      int var5 = this.spokes[var4];
      int var6 = Math.min(arcStride(var2), arcMost(var5));
      double var7 = Math.atan2(this.patches[var1].z - this.cz, this.patches[var1].x - this.cx) / (Math.PI * 2);
      int var9 = Math.floorMod((int)Math.floor((var7 - Math.floor(var7)) * var5 - 0.5 * (var4 % 2) + 1.0E-9), var5);
      return (long)var4 << 32 | var9 / var6;
   }

   private int groups(int var1) {
      if (this.groupCount[var1] < 0) {
         HashSet var2 = new HashSet();

         for (int var3 = 0; var3 < this.patches.length; var3++) {
            var2.add(this.group(var3, var1));
         }

         this.groupCount[var1] = var2.size();
      }

      return this.groupCount[var1];
   }

   private FrontDust.Patch[] aggregate(int var1) {
      FrontDust.Patch[] var2 = new FrontDust.Patch[this.patches.length];
      LinkedHashMap<Long, List<Integer>> var3 = new LinkedHashMap<>();

      for (int var4 = 0; var4 < this.patches.length; var4++) {
         var3.computeIfAbsent(this.group(var4, var1), var0 -> new ArrayList<>()).add(var4);
      }

      int var26 = ringStride(var1);

      for (List<Integer> var6 : var3.values()) {
         int var7 = (Integer)var6.get(0);
         int var8 = this.ring[var7] / var26 * var26;
         int var9 = this.spokes[var8];
         int var10 = Math.min(arcStride(var1), arcMost(var9));
         double var11 = 0.0;
         double var13 = 0.0;
         double var15 = 0.0;
         double var17 = 0.0;
         double var19 = 0.0;

         for (int var22 : var6) {
            FrontDust.Patch var23 = this.patches[var22];
            var11 += var23.area;
            var13 += var23.area * var23.contrast;
            var15 += var23.area * var23.x;
            var17 += var23.area * var23.y;
            var19 += var23.area * var23.z;
         }

         var15 /= var11;
         var17 /= var11;
         var19 /= var11;
         double var30 = Math.sqrt((var15 - this.cx) * (var15 - this.cx) + (var17 - this.cy) * (var17 - this.cy) + (var19 - this.cz) * (var19 - this.cz));
         FrontDust.Patch var31 = this.patches[var7];
         double var24 = 0.6 * Math.max(Math.min(var26, this.spokes.length - var8) * this.dr, var10 * 2 * Math.PI * this.radius[var8] / var9);
         var2[var7] = new FrontDust.Patch(
            var15,
            var17,
            var19,
            var30,
            this.front.arrivalSeconds(var30),
            BlastModel.chemicalPhaseSeconds(var30, this.front.tntKg, this.front.surface),
            var24,
            var11,
            var13 / var11,
            var31.windX,
            var31.windZ,
            var31.stability
         );
      }

      return var2;
   }

   static void reset() {
      LIVE.clear();
   }

   static int spokes(double var0, double var2) {
      return Math.max(6, (int)Math.ceil((Math.PI * 2) * var0 / var2));
   }

   static double fullTau(double var0, double var2, double var4) {
      return 0.5 * var0 * var2 / ((Math.PI * 2) * var4 * Math.min(0.65, var4));
   }

   static double seenUntil(double var0, double var2, double var4) {
      double var6 = Math.max(var4, 0.8);
      return var0 + var2 + 1.3 / BlastLitter.COVER_DUST_SETTLE * Math.log(Math.max(1.0, var6 / 0.004));
   }

   static void emitPatch(FrontDust.Patch var0, double var1, double var3, SmokeGrid.Sink var5) {
      if (var1 >= var0.until) {
         var5.blob(var0.x, var0.y, var0.z, 0.0, 0.0, 0.0, 0.0, 0.0, ALBEDO_R, ALBEDO_G, ALBEDO_B, 288.15, 0.0);
      } else {
         double var6 = var1 - var0.arrival;
         double var8 = envelope(var6, var0.phase);
         double var10 = Math.max(1.0, Math.hypot(var0.windX, var0.windZ)) * Math.max(0.0, var6);
         double var12 = Stability.sigmaY(var0.stability, var10);
         double var14 = var0.windX * Math.max(0.0, var6);
         double var16 = var0.windZ * Math.max(0.0, var6);
         double var18 = Math.max(0.0, var3 - var0.slant - Math.hypot(var14, var16));
         double var20 = Math.min(Math.hypot(var0.sigma, var12), var18 / 5.0);
         double var22 = Math.min(0.65, var20);
         double var24 = SmokeGrid.dustK(ALBEDO_R, ALBEDO_G, ALBEDO_B);
         double var26 = Math.max(0.8, fullTau(var0.area, var0.contrast, var0.sigma));
         double var28 = var20 > 0.0 && var22 > 0.0 ? Math.min(0.5 * var0.area * var0.contrast * var8, var26 * 2.0 * Math.PI * var20 * var22) / var24 : 0.0;
         var5.blob(var0.x + var14, var0.y + var22, var0.z + var16, var20, var22, 0.0, var28, 0.0, ALBEDO_R, ALBEDO_G, ALBEDO_B, 288.15, 0.0);
      }
   }

   @Override
   public boolean emit(double var1, SmokeGrid.Sink var3) {
      double var4 = BlastTime.seconds(BlastTime.ticks(), this.born, 20.0 * (var1 - SmokeGrid.seconds(0.0F)));
      if (!this.ended() && !(var4 >= this.end)) {
         double var6 = this.front.radiusAt(var4);

         for (FrontDust.Patch var11 : this.shown) {
            if (var11 == null) {
               var3.blob(this.cx, this.cy, this.cz, 0.0, 0.0, 0.0, 0.0, 0.0, ALBEDO_R, ALBEDO_G, ALBEDO_B, 288.15, 0.0);
            } else {
               emitPatch(var11, var4, var6, var3);
            }
         }

         return true;
      } else {
         return false;
      }
   }

   @Override
   public boolean ended() {
      return this.level != Minecraft.getInstance().level || BlastTime.seconds(BlastTime.ticks(), this.born, 0.0) >= this.end;
   }

   record Cover(int top, boolean leaves) {
   }

   interface Ground {
      @Nullable
      FrontDust.Cover at(int var1, int var2);
   }

   record Patch(
      double x,
      double y,
      double z,
      double slant,
      double arrival,
      double phase,
      double sigma,
      double area,
      double contrast,
      double windX,
      double windZ,
      double stability,
      double until
   ) {
      Patch(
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
         this(
            var1,
            var3,
            var5,
            var7,
            var9,
            var11,
            var13,
            var15,
            var17,
            var19,
            var21,
            var23,
            FrontDust.seenUntil(var9, var11, FrontDust.fullTau(var15, var17, var13))
         );
      }
   }
}
