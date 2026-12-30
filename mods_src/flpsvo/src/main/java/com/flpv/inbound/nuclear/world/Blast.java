package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.flash.FlashChar;
import com.flpv.inbound.registry.ModTags;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

record Blast(RuinWindow.Stamp stamp, int minY, int[] removed, List<long[]> trees, List<BlockState> treeLogs) {
   static final int SKY_DEPTH = 4;
   private static final int ROUND_ONE = 9;
   private static final double P0 = 14.7;
   static final double[] K = new double[]{0.0, 1.0, 2.0, 3.5};
   private static final int SLENDER = 4;
   private static final int MAX_TOPPLE = 6;
   private static final int GROUND_TOPPLE = 4;
   private static final int SIDE = 48;
   private static final int LO = 16;
   private static final int HI = 32;
   private static final Reference2ObjectOpenHashMap<BlockState, Blast.Props> PROPS = new Reference2ObjectOpenHashMap();
   private static volatile Reference2ObjectOpenHashMap<BlockState, Blast.Props> published = new Reference2ObjectOpenHashMap();
   private static boolean dirty;
   static int generation;
   static final Blast.PropsView SERVER = Blast::props;
   private static final BlockState AIR = Blocks.AIR.defaultBlockState();
   private static final BlockState WATER = Blocks.WATER.defaultBlockState();
   private static final ThreadLocal<Blast.Buffers> BUFFERS = ThreadLocal.withInitial(Blast.Buffers::new);

   static void clearProps() {
      generation++;
      PROPS.clear();
      published = new Reference2ObjectOpenHashMap();
      dirty = false;
   }

   static Blast.Props props(BlockState var0) {
      Blast.Props var1 = (Blast.Props)PROPS.get(var0);
      if (var1 == null) {
         PROPS.put(var0, var1 = computeProps(var0));
         dirty = true;
      }

      return var1;
   }

   static void ensure(BlockState var0) {
      props(var0);
   }

   static Blast.PropsView publish() {
      props(AIR);
      props(RuinWindow.MASS);
      props(WATER);
      if (dirty) {
         published = new Reference2ObjectOpenHashMap(PROPS);
         dirty = false;
      }

      Reference2ObjectOpenHashMap var0 = published;
      return var1 -> {
         Blast.Props var2 = (Blast.Props)var0.get(var1);
         if (var2 == null) {
            throw new IllegalStateException("Ruins: properties of state " + var1 + " not in the snapshot table");
         } else {
            return var2;
         }
      };
   }

   private static Blast.Props computeProps(BlockState var0) {
      BlockResponse var1 = BlockResponse.of(var0);
      boolean var2 = var0.getBlock() instanceof LiquidBlock;
      VoxelShape var3 = var0.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
      boolean var4 = !var2 && Block.isShapeFullBlock(var3);
      boolean var5 = var0.is(BlockTags.LEAVES);
      boolean var6 = var0.is(BlockTags.LOGS);
      boolean var7 = !var2 && !var5 && !var3.isEmpty();
      byte var8;
      if (var0.getBlock() instanceof FallingBlock || var1.thresholdPsi() <= 1.0F) {
         var8 = 0;
      } else if (!var6 && var1.kind() != BlockResponse.Kind.NONE && var1.kind() != BlockResponse.Kind.GROUND && !(var1.thresholdPsi() >= 12.0F)) {
         var8 = 4;
      } else {
         var8 = 6;
      }

      boolean var9 = !var2 && var0.hasProperty(BlockStateProperties.WATERLOGGED) && (Boolean)var0.getValue(BlockStateProperties.WATERLOGGED);
      float var10 = var0.getBlock().defaultDestroyTime();
      boolean var11 = !var0.isAir() && !var2 && (var10 < 0.0F || var10 >= 50.0F);
      int var12 = 0;

      for (int var13 = 0; var13 < RuinPlan.HEIGHTMAP_TYPES.length; var13++) {
         if (RuinPlan.HEIGHTMAP_TYPES[var13].isOpaque().test(var0)) {
            var12 |= 1 << var13;
         }
      }

      EmptyBlockGetter var14 = EmptyBlockGetter.INSTANCE;
      if (var0.isFaceSturdy(var14, BlockPos.ZERO, Direction.UP)) {
         var12 |= 16;
      }

      if (var0.isFlammable(var14, BlockPos.ZERO, Direction.UP)) {
         var12 |= 32;
      }

      if (var0.canBeReplaced()) {
         var12 |= 64;
      }

      if (var0.hasBlockEntity() || PoiTypes.forState(var0).isPresent()) {
         var12 |= 128;
      }

      if (var0.getFluidState().isSource()) {
         var12 |= 256;
      }

      if (var0.getFluidState().isEmpty()) {
         var12 |= 131072;
      }

      if (var0.useShapeForLightOcclusion()) {
         var12 |= 512;
      }

      if (var0.is(Blocks.GRASS_BLOCK) || var0.is(Blocks.PODZOL) || var0.is(Blocks.MYCELIUM)) {
         var12 |= 1024;
      }

      if (var0.is(Blocks.MOSS_BLOCK)) {
         var12 |= 2048;
      }

      if (var0.is(BlockTags.SAND)) {
         var12 |= 4096;
      }

      if (var0.is(BlockTags.DIRT)) {
         var12 |= 8192;
      }

      if (var0.is(Blocks.SNOW_BLOCK)) {
         var12 |= 16384;
      }

      if (var0.is(Blocks.SNOW)) {
         var12 |= 524288;
      }

      if (var0.is(BlockTags.SNOW)) {
         var12 |= 1048576;
      }

      if (!var2 && var0.getFluidState().isEmpty() && !var0.is(Blocks.DEAD_BUSH) && var0.is(ModTags.NUKE_PLANTS)) {
         var12 |= 262144;
      }

      if (var0.is(BlockTags.SOUL_FIRE_BASE_BLOCKS)) {
         var12 |= 32768;
      }

      if (var0.is(Blocks.FIRE)) {
         var12 |= 65536;
      }

      return new Blast.Props(
         var1,
         var0.isAir(),
         var4,
         var7,
         var8,
         var2,
         var9,
         var5,
         var6,
         var11,
         var10 >= 1.0F,
         var0.is(BlockTags.MINEABLE_WITH_AXE),
         var12,
         var0.getLightBlock(var14, BlockPos.ZERO),
         var0.getLightEmission(var14, BlockPos.ZERO),
         LightEngine.getOcclusionShape(var14, BlockPos.ZERO, var0, Direction.UP),
         LightEngine.getOcclusionShape(var14, BlockPos.ZERO, var0, Direction.DOWN),
         RuinPlan.normal(var0),
         FlashChar.material(var0) | FlashChar.hash(var0.getBlock()) << 2
      );
   }

   static double reflected(double var0) {
      return 2.0 * var0 * (102.89999999999999 + 4.0 * var0) / (102.89999999999999 + var0);
   }

   boolean gone(int var1, int var2, int var3) {
      int var4 = var2 - this.minY >> 4;
      return var4 < 0 ? false : Arrays.binarySearch(this.removed, var4 << 12 | (var2 & 15) << 8 | var3 << 4 | var1) >= 0;
   }

   static Blast solve(RuinWindow var0, Detonation var1, boolean var2, boolean var3) {
      Blast.Solver var4 = new Blast.Solver(var0, var1);

      Blast var5;
      try {
         var5 = var4.run(var2, var3);
      } finally {
         var4.close();
      }

      return var5;
   }

   static void releaseBuffers() {
      Blast.Buffers var0 = BUFFERS.get();
      if (!var0.busy) {
         var0.sky = new byte[0];
         var0.gone = new long[0];
      }
   }

   static int[] remnants(RuinWindow var0, Detonation var1, Blast[] var2, int var3, boolean var4) {
      if (!var4) {
         return new int[0];
      } else {
         Blast.Solver var5 = new Blast.Solver(var0, var1);

         int[] var6;
         try {
            var6 = var5.remnants(var2, var3);
         } finally {
            var5.close();
         }

         return var6;
      }
   }

   private static final class Buffers {
      byte[] sky = new byte[0];
      long[] gone = new long[0];
      boolean busy;
   }

   record Props(
      BlockResponse response,
      boolean air,
      boolean full,
      boolean bearing,
      int span,
      boolean fluid,
      boolean waterlogged,
      boolean leaves,
      boolean log,
      boolean fixed,
      boolean rubble,
      boolean wood,
      int flags,
      int lightBlock,
      int emission,
      VoxelShape occludeUp,
      VoxelShape occludeDown,
      BlockState normal,
      int flash
   ) {
      static final int OPAQUE = 1;
      static final int STURDY_UP = 16;
      static final int FLAMMABLE = 32;
      static final int REPLACEABLE = 64;
      static final int SLOW = 128;
      static final int SOURCE = 256;
      static final int SHAPE_LIGHT = 512;
      static final int GRASS = 1024;
      static final int MOSS = 2048;
      static final int SAND = 4096;
      static final int DIRT = 8192;
      static final int SNOW = 16384;
      static final int SOUL_BASE = 32768;
      static final int FIRE = 65536;
      static final int NO_FLUID = 131072;
      static final int PLANT = 262144;
      static final int SNOW_LAYER = 524288;
      static final int SNOWY_TOP = 1048576;

      boolean is(int var1) {
         return (this.flags & var1) != 0;
      }

      int flashMaterial() {
         return this.flash & 3;
      }

      int flashHash() {
         return this.flash >>> 2;
      }

      boolean opaque(int var1) {
         return (this.flags & 1 << var1) != 0;
      }

      float threshold() {
         return this.response.thresholdPsi();
      }

      boolean breakable() {
         return this.response.kind() != BlockResponse.Kind.NONE && !this.log;
      }
   }

   interface PropsView {
      Blast.Props get(BlockState var1);
   }

   private static final class Solver {
      final RuinWindow w;
      final Detonation d;
      final Vec3 burst;
      final int yb;
      final int yt;
      final int h;
      final int[] lowTop = new int[2304];
      final byte[] sky;
      final long[] gone;
      final Blast.Buffers pooled;
      final List<long[]> trees = new ArrayList<>();
      final List<BlockState> treeLogs = new ArrayList<>();

      int[] remnants(Blast[] var1, int var2) {
         this.skyAir();
         IntArrayList var3 = new IntArrayList();

         for (int var4 = 0; var4 < 9; var4++) {
            if (var1[var4] != null) {
               int var5 = var4 % 3 << 4;
               int var6 = var4 / 3 << 4;

               for (int var10 : var1[var4].removed()) {
                  int var11 = var5 + (var10 & 15);
                  int var12 = var6 + (var10 >> 4 & 15);
                  int var13 = this.w.minY + (var10 >>> 12 << 4) + (var10 >> 8 & 15);
                  if (this.inside(var11, var13, var12)) {
                     int var14 = this.idx(var11, var13, var12);
                     set(this.gone, var14);
                     var3.add(var14);
                  }
               }
            }
         }

         IntArrayList var15 = new IntArrayList();
         if (!var3.isEmpty()) {
            this.aroundBreaks(var3, var2, var15);
         }

         int[] var16 = new int[var15.size()];

         for (int var17 = 0; var17 < var16.length; var17++) {
            int var18 = var15.getInt(var17);
            int var19 = var18 % 48;
            int var20 = var18 / 48 % 48;
            int var21 = var18 / 2304 + this.yb;
            var16[var17] = var19 | var20 << 6 | var21 - this.w.minY << 12;
         }

         return var16;
      }

      Solver(RuinWindow var1, Detonation var2) {
         this.w = var1;
         this.d = var2;
         this.burst = var2.burst();
         int var3 = Integer.MAX_VALUE;
         int var4 = var1.minY;

         for (int var5 = 0; var5 < 48; var5++) {
            for (int var6 = 0; var6 < 48; var6++) {
               int var7 = var1.top(var6, var5);
               if (var7 != Integer.MIN_VALUE) {
                  var4 = Math.max(var4, var7);
               }
            }
         }

         byte var11 = 5;
         int[] var12 = new int[2304];

         for (int var13 = 0; var13 < 48; var13++) {
            for (int var8 = 0; var8 < 48; var8++) {
               int var9 = Integer.MAX_VALUE;

               for (int var10 = Math.max(0, var8 - var11); var10 <= Math.min(47, var8 + var11); var10++) {
                  var9 = Math.min(var9, this.topOr(var10, var13));
               }

               var12[var13 * 48 + var8] = var9;
            }
         }

         for (int var14 = 0; var14 < 48; var14++) {
            for (int var16 = 0; var16 < 48; var16++) {
               int var18 = Integer.MAX_VALUE;

               for (int var20 = Math.max(0, var14 - var11); var20 <= Math.min(47, var14 + var11); var20++) {
                  var18 = Math.min(var18, var12[var20 * 48 + var16]);
               }

               this.lowTop[var14 * 48 + var16] = var18;
               var3 = Math.min(var3, var18);
            }
         }

         this.yb = Math.max(var1.minY, Math.min(var3, var4) - 4 - 2);
         this.yt = Math.min(var1.maxY - 1, var4 + 1);
         this.h = Math.max(1, this.yt - this.yb + 1);
         int var15 = 2304 * this.h;
         int var17 = var15 + 63 >> 6;
         Blast.Buffers var19 = Blast.BUFFERS.get();
         if (var19.busy) {
            this.sky = new byte[var15];
            this.gone = new long[var17];
            this.pooled = null;
         } else {
            if (var19.sky.length < var15) {
               var19.sky = new byte[var15];
            }

            if (var19.gone.length < var17) {
               var19.gone = new long[var17];
            }

            Arrays.fill(var19.sky, 0, var15, (byte)0);
            Arrays.fill(var19.gone, 0, var17, 0L);
            this.sky = var19.sky;
            this.gone = var19.gone;
            var19.busy = true;
            this.pooled = var19;
         }
      }

      void close() {
         if (this.pooled != null) {
            this.pooled.busy = false;
         }
      }

      int topOr(int var1, int var2) {
         int var3 = this.w.top(var1, var2);
         return var3 == Integer.MIN_VALUE ? this.w.minY - 1 : var3;
      }

      int idx(int var1, int var2, int var3) {
         return ((var2 - this.yb) * 48 + var3) * 48 + var1;
      }

      boolean inside(int var1, int var2, int var3) {
         return var1 >= 0 && var1 < 48 && var3 >= 0 && var3 < 48 && var2 >= this.yb && var2 <= this.yt;
      }

      static boolean bit(long[] var0, int var1) {
         return (var0[var1 >> 6] & 1L << (var1 & 63)) != 0L;
      }

      static void set(long[] var0, int var1) {
         var0[var1 >> 6] = var0[var1 >> 6] | 1L << (var1 & 63);
      }

      boolean isGone(int var1, int var2, int var3) {
         return this.inside(var1, var2, var3) && bit(this.gone, this.idx(var1, var2, var3));
      }

      boolean open(int var1, int var2, int var3) {
         if (var1 < 0 || var1 >= 48 || var3 < 0 || var3 >= 48) {
            return false;
         } else if (var2 >= this.w.maxY) {
            return true;
         } else if (var2 > this.w.top(var1, var3)) {
            return this.w.has(var1, var3);
         } else if (var2 >= this.yb && var2 <= this.yt) {
            int var4 = this.idx(var1, var2, var3);
            return this.sky[var4] > 0 || bit(this.gone, var4);
         } else {
            return false;
         }
      }

      Blast run(boolean var1, boolean var2) {
         if (var1) {
            this.skyAir();
            if (var2) {
               this.fellTrees();
            }

            IntArrayList var3 = new IntArrayList();

            for (int var4 = 7; var4 < 41; var4++) {
               for (int var5 = 7; var5 < 41; var5++) {
                  int var6 = this.w.top(var5, var4);
                  if (var6 != Integer.MIN_VALUE && this.w.has(var5, var4)) {
                     int var7 = Math.max(this.yb, Math.min(var6, this.lowTop[var4 * 48 + var5]) - 4 - 1);
                     double var8 = Blast.reflected(
                        this.d.psi(new Vec3(this.w.x0 + var5 + 0.5, Mth.clamp(this.burst.y, var7, var6 + 1), this.w.z0 + var4 + 0.5))
                     );

                     for (int var10 = Math.min(var6, this.yt); var10 >= var7; var10--) {
                        Blast.Props var11 = this.w.props(var5, var10, var4);
                        if (!var11.air() && !this.isGone(var5, var10, var4) && var11.breakable() && !(var11.threshold() * 0.85 > var8 * 64.0 / Blast.K[3])) {
                           this.decide(var5, var10, var4, var11, var8, var3, true);
                        }
                     }
                  }
               }
            }

            for (int var13 = 0; var13 < var3.size(); var13++) {
               set(this.gone, var3.getInt(var13));
            }

            IntArrayList var14 = new IntArrayList();
            this.aroundBreaks(var3, 0, var14);

            for (int var17 = 0; var17 < var14.size(); var17++) {
               set(this.gone, var14.getInt(var17));
            }
         }

         IntArrayList var12 = new IntArrayList();

         for (int var15 = this.yb; var15 <= this.yt; var15++) {
            for (int var18 = 16; var18 < 32; var18++) {
               for (int var19 = 16; var19 < 32; var19++) {
                  if (bit(this.gone, this.idx(var19, var15, var18))) {
                     var12.add(var15 - this.w.minY >> 4 << 12 | (var15 & 15) << 8 | var18 - 16 << 4 | var19 - 16);
                  }
               }
            }
         }

         int[] var16 = var12.toIntArray();
         Arrays.sort(var16);
         return new Blast(this.w.stamp(), this.w.minY, var16, this.trees, this.treeLogs);
      }

      void aroundBreaks(IntArrayList var1, int var2, IntArrayList var3) {
         IntArrayList var4 = new IntArrayList(var1);

         for (int var5 = 0; var5 < var4.size(); var5++) {
            int var6 = var4.getInt(var5);
            int var7 = var6 % 48;
            int var8 = var6 / 48 % 48;
            int var9 = var6 / 2304 + this.yb;
            byte var10 = bit(this.gone, var6) ? 0 : this.sky[var6];

            for (Direction var14 : Direction.values()) {
               int var15 = var7 + var14.getStepX();
               int var16 = var9 + var14.getStepY();
               int var17 = var8 + var14.getStepZ();
               if (var15 >= 7 && var15 < 41 && var17 >= 7 && var17 < 41 && this.inside(var15, var16, var17) && var16 <= this.w.top(var15, var17)) {
                  int var18 = this.idx(var15, var16, var17);
                  if (!bit(this.gone, var18) && this.sky[var18] == 0 && this.w.air(var15, var16, var17)) {
                     this.sky[var18] = (byte)Math.min(127, var10 + 1);
                     var4.add(var18);
                  }
               }
            }
         }

         IntOpenHashSet var20 = new IntOpenHashSet();

         for (int var21 = 0; var21 < var4.size(); var21++) {
            int var22 = var4.getInt(var21);
            int var23 = var22 % 48;
            int var24 = var22 / 48 % 48;
            int var25 = var22 / 2304 + this.yb;

            for (Direction var29 : Direction.values()) {
               int var30 = var23 + var29.getStepX();
               int var31 = var25 + var29.getStepY();
               int var32 = var24 + var29.getStepZ();
               if (var30 >= 16 - var2 && var30 < 32 + var2 && var32 >= 16 - var2 && var32 < 32 + var2 && var31 >= this.yb && var31 <= this.yt) {
                  int var33 = this.idx(var30, var31, var32);
                  if (!bit(this.gone, var33) && var20.add(var33)) {
                     Blast.Props var19 = this.w.props(var30, var31, var32);
                     if (!var19.air() && var19.breakable()) {
                        this.decide(var30, var31, var32, var19, Double.MAX_VALUE, var3, false);
                     }
                  }
               }
            }
         }
      }

      void decide(int var1, int var2, int var3, Blast.Props var4, double var5, IntArrayList var7, boolean var8) {
         int var9 = this.w.x0 + var1;
         int var10 = this.w.z0 + var3;
         double var11 = var9 + 0.5;
         double var13 = var2 + 0.5;
         double var15 = var10 + 0.5;
         double var17 = this.burst.x - var11;
         double var19 = this.burst.y - var13;
         double var21 = this.burst.z - var15;
         double var23 = Math.sqrt(var17 * var17 + var19 * var19 + var21 * var21);
         if (var23 < 1.0E-6) {
            var23 = 1.0E-6;
         }

         double var25 = var19 / var23;
         double var27 = Math.hypot(var17, var21);
         double var29 = var27 < 1.0E-6 ? 0.0 : var17 / var27;
         double var31 = var27 < 1.0E-6 ? 0.0 : var21 / var27;
         double var33 = -2.0;
         Axis var35 = null;

         for (Direction var39 : Direction.values()) {
            if (this.open(var1 + var39.getStepX(), var2 + var39.getStepY(), var3 + var39.getStepZ())) {
               double var40 = var39.getAxis() == Axis.Y ? var39.getStepY() * var25 : var39.getStepX() * var29 + var39.getStepZ() * var31;
               if (var40 > var33) {
                  var33 = var40;
                  var35 = var39.getAxis();
               }
            }
         }

         if (!(var33 < -1.0)) {
            long var55 = this.thickness(var1, var2, var3, var4);
            int var56 = (int)(var55 & 7L);
            int var57 = 0;
            if (var56 > 3) {
               if (var4.leaves() || var27 < 1.0E-6) {
                  return;
               }

               while (var57 < 64 && var2 + var57 + 1 <= this.w.maxY - 1 && !this.w.air(var1, var2 + var57 + 1, var3)) {
                  var57++;
               }

               if (var57 < 4) {
                  return;
               }
            }

            double var58 = this.d.psi(new Vec3(var11, var13, var15));
            double var42 = Blast.reflected(var58);
            int var44 = Mth.murmurHash3Mixer(Long.hashCode(BlockPos.asLong(var9, var2, var10)));
            boolean var45 = var56 <= 3 && (var4.response().kind() != BlockResponse.Kind.GROUND || this.ends(var1, var2, var3, var55));
            if (var45) {
               double var46 = var33 > 0.0 ? Math.max(var58, var42 * var33) : var58;
               if (var4.response().breaksAt(var46 / Blast.K[var56], var44)) {
                  int var48 = (int)(var55 >> 3 & 3L);
                  if (var33 > 0.0 && var35.ordinal() == var48 && var56 > 1) {
                     int var49 = (int)(var55 >> 5 & 3L);
                     int var50 = (int)(var55 >> 7 & 3L);
                     int var51 = var48 == 0 ? 1 : 0;
                     int var52 = var48 == 1 ? 1 : 0;
                     int var53 = var48 == 2 ? 1 : 0;

                     for (int var54 = -var50; var54 <= var49; var54++) {
                        this.take(var1 + var51 * var54, var2 + var52 * var54, var3 + var53 * var54, var7);
                     }
                  } else {
                     var7.add(this.idx(var1, var2, var3));
                  }

                  return;
               }
            }

            if (var56 <= 3) {
               if (var4.leaves() || var27 < 1.0E-6) {
                  return;
               }

               while (var57 < 64 && var2 + var57 + 1 <= this.w.maxY - 1 && !this.w.air(var1, var2 + var57 + 1, var3)) {
                  var57++;
               }

               if (var57 < 4) {
                  return;
               }
            }

            this.topple(var1, var2, var3, var4, var42, var29, var31, var57, var44, var7, var8);
         }
      }

      boolean ends(int var1, int var2, int var3, long var4) {
         int var6 = (int)(var4 >> 3 & 3L);
         int var7 = (int)(var4 >> 5 & 3L);
         int var8 = (int)(var4 >> 7 & 3L);
         int var9 = var6 == 0 ? 1 : 0;
         int var10 = var6 == 1 ? 1 : 0;
         int var11 = var6 == 2 ? 1 : 0;
         return this.open(var1 + var9 * (var7 + 1), var2 + var10 * (var7 + 1), var3 + var11 * (var7 + 1))
            && this.open(var1 - var9 * (var8 + 1), var2 - var10 * (var8 + 1), var3 - var11 * (var8 + 1));
      }

      void take(int var1, int var2, int var3, IntArrayList var4) {
         if (this.inside(var1, var2, var3)) {
            Blast.Props var5 = this.w.props(var1, var2, var3);
            if (var5.breakable() && var5.full()) {
               var4.add(this.idx(var1, var2, var3));
            }
         }
      }

      void topple(
         int var1, int var2, int var3, Blast.Props var4, double var5, double var7, double var9, int var11, int var12, IntArrayList var13, boolean var14
      ) {
         boolean var15 = Math.abs(var7) >= Math.abs(var9);
         int var16 = var15 ? (var7 > 0.0 ? -1 : 1) : (var9 > 0.0 ? -1 : 1);
         double var17 = var15 ? Math.abs(var7) : Math.abs(var9);
         int var19 = var15 ? var1 - var16 : var1;
         int var20 = var15 ? var3 : var3 - var16;
         if (this.open(var19, var2, var20)) {
            int var21 = var4.response().kind() == BlockResponse.Kind.GROUND ? 4 : 6;
            int var22 = 0;

            while (var22 <= var21 && this.full(var15 ? var1 + var16 * var22 : var1, var2, var15 ? var3 : var3 + var16 * var22)) {
               var22++;
            }

            if (var22 != 0 && var22 <= var21) {
               int var23 = var15 ? var1 + var16 * var22 : var1;
               int var24 = var15 ? var3 : var3 + var16 * var22;
               if (this.open(var23, var2, var24)) {
                  var11 = this.freeHeight(var1, var2, var3, var23, var24, var11);
                  if (var11 >= 4 * var22) {
                     if (!var14) {
                        int var25 = 0;
                        int var26 = 0;

                        while (var25 < var21 && this.full(var15 ? var1 : var1 + var25 + 1, var2, var15 ? var3 + var25 + 1 : var3)) {
                           var25++;
                        }

                        while (var26 < var21 && this.full(var15 ? var1 : var1 - var26 - 1, var2, var15 ? var3 - var26 - 1 : var3)) {
                           var26++;
                        }

                        if (var25 + var26 + 1 > var21) {
                           return;
                        }
                     }

                     if (var4.response().breaksAt(var5 * var17 * var11 / var22 / Blast.K[3], var12)) {
                        for (int var29 = 0; var29 < var22; var29++) {
                           int var30 = var15 ? var1 + var16 * var29 : var1;
                           int var27 = var15 ? var3 : var3 + var16 * var29;
                           if (this.w.has(var30, var27)) {
                              this.take(var30, var2, var27, var13);
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      int freeHeight(int var1, int var2, int var3, int var4, int var5, int var6) {
         int var7;
         for (var7 = 0; var7 < var6; var7++) {
            int var8 = var2 + var7 + 1;
            if (this.isGone(var1, var8, var3) || this.w.air(var1, var8, var3) || !this.isGone(var4, var8, var5) && !this.w.air(var4, var8, var5)) {
               break;
            }
         }

         return var7;
      }

      boolean full(int var1, int var2, int var3) {
         if (this.isGone(var1, var2, var3)) {
            return false;
         } else {
            Blast.Props var4 = this.w.props(var1, var2, var3);
            return var4.full() || var4.fluid();
         }
      }

      boolean solid(int var1, int var2, int var3) {
         return !this.isGone(var1, var2, var3) && this.w.props(var1, var2, var3).full();
      }

      boolean wet(int var1, int var2, int var3) {
         return this.inside(var1, var2, var3) && !this.isGone(var1, var2, var3) && this.w.props(var1, var2, var3).fluid();
      }

      long thickness(int var1, int var2, int var3, Blast.Props var4) {
         if (!var4.full()) {
            return 9L;
         } else {
            int var5 = 4;
            int var6 = 0;
            int var7 = 0;
            int var8 = 0;

            for (int var9 = 0; var9 < 3 && var5 > 1; var9++) {
               int var10 = var9 == 0 ? 1 : 0;
               int var11 = var9 == 1 ? 1 : 0;
               int var12 = var9 == 2 ? 1 : 0;
               int var13 = 0;
               int var14 = 0;

               while (var13 < 3 && this.solid(var1 + var10 * (var13 + 1), var2 + var11 * (var13 + 1), var3 + var12 * (var13 + 1))) {
                  var13++;
               }

               if (var13 < 3) {
                  while (var14 < 3 && this.solid(var1 - var10 * (var14 + 1), var2 - var11 * (var14 + 1), var3 - var12 * (var14 + 1))) {
                     var14++;
                  }

                  if (var14 < 3
                     && var13 + var14 + 1 < var5
                     && (
                        !this.wet(var1 + var10 * (var13 + 1), var2 + var11 * (var13 + 1), var3 + var12 * (var13 + 1))
                           || !this.wet(var1 - var10 * (var14 + 1), var2 - var11 * (var14 + 1), var3 - var12 * (var14 + 1))
                     )) {
                     var5 = var13 + var14 + 1;
                     var6 = var9;
                     var7 = var13;
                     var8 = var14;
                  }
               }
            }

            return var5 | (long)var6 << 3 | (long)var7 << 5 | (long)var8 << 7;
         }
      }

      void skyAir() {
         IntArrayList var1 = new IntArrayList();

         for (int var2 = 0; var2 < 48; var2++) {
            for (int var3 = 0; var3 < 48; var3++) {
               int var4 = this.w.top(var3, var2);
               if (var4 != Integer.MIN_VALUE && this.w.has(var3, var2)) {
                  int var5 = Math.max(this.yb, Math.min(var4, this.lowTop[var2 * 48 + var3]) - 1);

                  for (Direction var7 : Plane.HORIZONTAL) {
                     int var8 = var3 + var7.getStepX();
                     int var9 = var2 + var7.getStepZ();
                     if (var8 >= 0 && var8 < 48 && var9 >= 0 && var9 < 48 && this.w.has(var8, var9)) {
                        for (int var10 = Math.max(var5, this.topOr(var8, var9) + 1); var10 <= Math.min(var4, this.yt); var10++) {
                           int var11 = this.idx(var3, var10, var2);
                           if (this.sky[var11] == 0 && this.w.air(var3, var10, var2)) {
                              this.sky[var11] = 1;
                              var1.add(var11);
                           }
                        }
                     }
                  }
               }
            }
         }

         for (int var16 = 0; var16 < var1.size(); var16++) {
            int var17 = var1.getInt(var16);
            byte var18 = this.sky[var17];
            if (var18 < 4) {
               int var19 = var17 % 48;
               int var20 = var17 / 48 % 48;
               int var21 = var17 / 2304 + this.yb;

               for (Direction var25 : Direction.values()) {
                  int var12 = var19 + var25.getStepX();
                  int var13 = var21 + var25.getStepY();
                  int var14 = var20 + var25.getStepZ();
                  if (this.inside(var12, var13, var14) && var13 <= this.w.top(var12, var14)) {
                     int var15 = this.idx(var12, var13, var14);
                     if (this.sky[var15] == 0 && this.w.air(var12, var13, var14)) {
                        this.sky[var15] = (byte)(var18 + 1);
                        var1.add(var15);
                     }
                  }
               }
            }
         }
      }

      void fellTrees() {
         for (int var1 = 7; var1 < 41; var1++) {
            for (int var2 = 7; var2 < 41; var2++) {
               int var3 = this.w.top(var2, var1);
               if (var3 != Integer.MIN_VALUE && this.w.has(var2, var1)) {
                  for (int var4 = Math.min(var3, this.yt); var4 > this.yb; var4--) {
                     Blast.Props var5 = this.w.props(var2, var4, var1);
                     if (var5.log() && !this.isGone(var2, var4, var1)) {
                        Blast.Props var6 = this.w.props(var2, var4 - 1, var1);
                        if (!var6.log() && !var6.leaves() && var6.bearing()) {
                           int var7 = this.w.x0 + var2;
                           int var8 = this.w.z0 + var1;
                           if (!(this.d.psi(new Vec3(var7 + 0.5, var4 + 0.5, var8 + 0.5)) < var5.threshold())) {
                              int var9 = 0;

                              while (var9 < 24 && var4 + var9 <= this.yt && this.w.props(var2, var4 + var9, var1).log()) {
                                 var9++;
                              }

                              if (this.w.props(var2, var4 + var9, var1).leaves() || this.nearLeaves(var2, var4 + var9 - 1, var1)) {
                                 BlockState var10 = this.w.get(var2, var4, var1);

                                 for (int var11 = 0; var11 < var9; var11++) {
                                    set(this.gone, this.idx(var2, var4 + var11, var1));
                                 }

                                 if (var2 >= 16 && var2 < 32 && var1 >= 16 && var1 < 32) {
                                    double var16 = var7 - this.burst.x;
                                    double var13 = var8 - this.burst.z;
                                    Direction var15 = Math.abs(var16) > Math.abs(var13)
                                       ? (var16 > 0.0 ? Direction.EAST : Direction.WEST)
                                       : (var13 > 0.0 ? Direction.SOUTH : Direction.NORTH);
                                    this.trees.add(new long[]{BlockPos.asLong(var7, var4, var8), var9, var15.get3DDataValue()});
                                    this.treeLogs.add(var10);
                                 }
                                 break;
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      boolean nearLeaves(int var1, int var2, int var3) {
         for (Direction var7 : Direction.values()) {
            if (this.w.props(var1 + var7.getStepX(), var2 + var7.getStepY(), var3 + var7.getStepZ()).leaves()) {
               return true;
            }
         }

         return false;
      }
   }
}
