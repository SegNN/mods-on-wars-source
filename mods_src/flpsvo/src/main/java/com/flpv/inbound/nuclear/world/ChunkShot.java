package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.util.Palettes;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.BitStorage;
import net.minecraft.util.ZeroBitStorage;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.GlobalPalette;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.Palette;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainer.Data;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.lighting.ChunkSkyLightSources;
import org.jetbrains.annotations.Nullable;

final class ChunkShot {
   private static final BlockState AIR = Blocks.AIR.defaultBlockState();
   private static final AtomicLong SERIALS = new AtomicLong();
   private static final long AIR_PRINT = 25214903917L;
   final int x;
   final int z;
   final int id;
   final long serial = SERIALS.incrementAndGet();
   final long[] prints;
   private final int generation;
   final boolean ruined;
   @Nullable
   private final RuinPlan old;
   @Nullable
   final int[] oldTops;
   final int minY;
   final int sections;
   private final PalettedContainer<BlockState>[] states;
   final int[] surface;
   final int[] solid;
   final int[] heights;
   @Nullable
   final int[] sky;
   private final AtomicReferenceArray<ChunkShot.Sec> props;
   final long bytes;
   @Nullable
   private long[] liveNormals;
   @Nullable
   private boolean[] liveKnown;
   private static final Predicate<BlockState> FIRE = var0 -> var0.getBlock() instanceof BaseFireBlock;

   private ChunkShot(
      int var1,
      int var2,
      int var3,
      @Nullable RuinPlan var4,
      boolean var5,
      int var6,
      PalettedContainer<BlockState>[] var7,
      int[] var8,
      @Nullable int[] var9,
      @Nullable long[] var10,
      @Nullable long[] var11,
      @Nullable boolean[] var12
   ) {
      this.generation = Blast.generation;
      this.surface = new int[256];
      this.solid = new int[256];
      this.x = var1;
      this.z = var2;
      this.id = var3;
      this.ruined = var5;
      this.old = var4;
      this.minY = var6;
      this.states = var7;
      this.sections = var7.length;
      this.heights = var8;
      this.sky = var9;
      this.prints = new long[var7.length];

      for (int var13 = 0; var13 < var7.length; var13++) {
         this.prints[var13] = var10 != null ? var10[var13] : rawPrint(var7[var13]);
      }

      this.liveNormals = var11;
      this.liveKnown = var12;
      long var19 = 0L;

      for (PalettedContainer var18 : var7) {
         if (var18 != null) {
            var19 += var18.getSerializedSize();
            register(var18);
         }
      }

      int var20 = type(Types.WORLD_SURFACE);
      int var21 = type(Types.MOTION_BLOCKING_NO_LEAVES);

      for (int var22 = 0; var22 < 256; var22++) {
         this.surface[var22] = var8[var20 * 256 + var22] - 1;
         this.solid[var22] = var8[var21 * 256 + var22] - 1;
      }

      if (var4 != null) {
         this.oldTops = var4.oldTops(var6);
         var4.forEachOld(ChunkShot::ensure);
      } else {
         this.oldTops = null;
      }

      this.props = new AtomicReferenceArray<>(this.sections);
      this.bytes = var19 + 4L * (var8.length + 512 + (var9 == null ? 0 : 256)) + 64L * this.sections + 256L;
   }

   static int type(Types var0) {
      for (int var1 = 0; var1 < RuinPlan.HEIGHTMAP_TYPES.length; var1++) {
         if (RuinPlan.HEIGHTMAP_TYPES[var1] == var0) {
            return var1;
         }
      }

      throw new IllegalStateException(var0.name());
   }

   private static void register(PalettedContainer<BlockState> var0) {
      boolean[] var1 = new boolean[]{false};
      if (var0.maybeHas(var1x -> {
         var1[0] = true;
         ensure(var1x);
         return false;
      }) && !var1[0]) {
         var0.getAll(ChunkShot::ensure);
      }
   }

   private static void ensure(BlockState var0) {
      Blast.ensure(var0);
      if (var0.hasProperty(BlockStateProperties.AXIS)) {
         for (Axis var2 : BlockStateProperties.AXIS.getPossibleValues()) {
            Blast.ensure((BlockState)var0.setValue(BlockStateProperties.AXIS, var2));
         }
      }
   }

   static ChunkShot take(LevelChunk var0, @Nullable RuinContext.Applied var1, @Nullable RuinPlan var2, boolean var3) {
      LevelChunkSection[] var4 = var0.getSections();
      PalettedContainer[] var5 = new PalettedContainer[var4.length];
      boolean[] var6 = var2 == null && !var3 ? null : new boolean[var4.length];

      for (int var7 = 0; var7 < var4.length; var7++) {
         if (!var4[var7].hasOnlyAir()) {
            boolean var8 = var2 != null ? var2.touches(var7) : var3 && Palettes.contains(var4[var7].getStates(), FIRE);
            var5[var7] = var8 ? RuinPlan.copyStates(var4[var7].getStates()) : var4[var7].getStates().copy();
            if (var6 != null) {
               var6[var7] = var8;
            }
         }
      }

      int[] var13 = new int[RuinPlan.HEIGHTMAP_TYPES.length * 256];

      for (int var14 = 0; var14 < RuinPlan.HEIGHTMAP_TYPES.length; var14++) {
         Heightmap var9 = var0.getOrCreateHeightmapUnprimed(RuinPlan.HEIGHTMAP_TYPES[var14]);

         for (int var10 = 0; var10 < 256; var10++) {
            var13[var14 * 256 + var10] = var9.getFirstAvailable(var10 & 15, var10 >> 4);
         }
      }

      int[] var15 = new int[256];
      ChunkSkyLightSources var16 = var0.getSkyLightSources();

      for (int var17 = 0; var17 < 256; var17++) {
         var15[var17] = var16.get(var17);
      }

      long[] var18 = null;
      long[] var11 = null;
      if (var6 != null) {
         var18 = new long[var4.length];
         var11 = new long[var4.length];

         for (int var12 = 0; var12 < var4.length; var12++) {
            var18[var12] = rawPrint(var4[var12]);
            if (var6[var12]) {
               var11[var12] = normalPrint(var4[var12]);
            }
         }

         if (var2 != null) {
            var2.unflash(var5, var0.getMinBuildHeight(), var13, var15);
         } else {
            RuinPlan.unfire(var5, var6, var0.getMinBuildHeight(), var13, var15);
         }
      }

      ChunkPos var19 = var0.getPos();
      return new ChunkShot(
         var19.x,
         var19.z,
         System.identityHashCode(var0),
         var1 == null ? null : var1.plan(),
         var1 != null,
         var0.getMinBuildHeight(),
         var5,
         var13,
         var15,
         var18,
         var11,
         var6
      );
   }

   static ChunkShot fromDisk(DiskShots.Read var0, @Nullable RuinContext.Applied var1, @Nullable RuinPlan var2, boolean var3) {
      PalettedContainer[] var4 = var0.states();
      int[] var5 = var0.heights();
      if (var2 != null || var3) {
         var4 = (PalettedContainer[])var4.clone();
         boolean[] var6 = new boolean[var4.length];

         for (int var7 = 0; var7 < var4.length; var7++) {
            boolean var8;
            if (var4[var7] != null && (var2 != null ? var2.touches(var7) : Palettes.contains(var4[var7], FIRE))) {
               var8 = true;
            } else {
               var8 = false;
            }

            var6[var7] = var8;
            if (var6[var7]) {
               var4[var7] = RuinPlan.copyStates(var4[var7]);
            }
         }

         var5 = (int[])var5.clone();
         if (var2 != null) {
            var2.unflash(var4, var0.minY(), var5, (int[])null);
         } else {
            RuinPlan.unfire(var4, var6, var0.minY(), var5, (int[])null);
         }
      }

      return new ChunkShot(
         var0.pos().x,
         var0.pos().z,
         0,
         var1 == null ? null : var1.plan(),
         var1 != null,
         var0.minY(),
         var4,
         var5,
         (int[])null,
         (long[])null,
         (long[])null,
         (boolean[])null
      );
   }

   void relive(LevelChunk var1, RuinPlan var2) {
      LevelChunkSection[] var3 = var1.getSections();
      if (this.liveNormals == null) {
         this.liveNormals = new long[this.sections];
         this.liveKnown = new boolean[this.sections];
      }

      for (int var4 = 0; var4 < this.sections; var4++) {
         if (var2.touches(var4)) {
            this.prints[var4] = rawPrint(var3[var4]);
            this.liveNormals[var4] = normalPrint(var3[var4]);
            this.liveKnown[var4] = true;
         }
      }
   }

   boolean current(LevelChunk var1, @Nullable RuinContext.Applied var2) {
      if (System.identityHashCode(var1) == this.id && this.fresh() && this.ruined == (var2 != null)) {
         return var2 != null ? var2.plan() == this.old : this.sameBlocks(var1);
      } else {
         return false;
      }
   }

   private boolean sameBlocks(LevelChunk var1) {
      LevelChunkSection[] var2 = var1.getSections();
      if (var2.length != this.sections) {
         return false;
      } else {
         long[] var3 = this.liveNormals;
         boolean[] var4 = this.liveKnown;

         for (int var5 = 0; var5 < this.sections; var5++) {
            long var6 = rawPrint(var2[var5]);
            if (var6 != this.prints[var5]) {
               if (normalPrint(var2[var5]) != (var3 != null && var4[var5] ? var3[var5] : normalPrint(this.states[var5], RuinPlan::normal))) {
                  return false;
               }

               this.prints[var5] = var6;
            }
         }

         return true;
      }
   }

   long[] normalPrints(Blast.PropsView var1) {
      long[] var2 = new long[this.sections];

      for (int var3 = 0; var3 < this.sections; var3++) {
         var2[var3] = normalPrint(this.states[var3], var1x -> var1.get(var1x).normal());
      }

      return var2;
   }

   static long rawPrint(LevelChunkSection var0) {
      return rawPrint(var0.hasOnlyAir() ? null : var0.getStates());
   }

   static long rawPrint(@Nullable PalettedContainer<BlockState> var0) {
      if (var0 == null) {
         return 25214903917L;
      } else {
         Data var1 = var0.data;
         long var2 = var1.storage().getBits();
         Palette var4 = var1.palette();
         if (!(var4 instanceof GlobalPalette)) {
            for (int var5 = 0; var5 < var4.getSize(); var5++) {
               var2 = mix(var2, System.identityHashCode(var4.valueFor(var5)));
            }
         }

         for (long var8 : var1.storage().getRaw()) {
            var2 = mix(var2, var8);
         }

         return var2;
      }
   }

   static long normalPrint(LevelChunkSection var0) {
      return normalPrint(var0.hasOnlyAir() ? null : var0.getStates(), RuinPlan::normal);
   }

   static long normalPrint(@Nullable PalettedContainer<BlockState> var0, Function<BlockState, BlockState> var1) {
      if (var0 == null) {
         return 25214903917L;
      } else {
         Data var2 = var0.data;
         Palette var3 = var2.palette();
         BitStorage var4 = var2.storage();
         long var5 = 0L;
         if (var3 instanceof GlobalPalette) {
            Int2IntOpenHashMap var7 = new Int2IntOpenHashMap();

            for (int var8 = 0; var8 < var4.getSize(); var8++) {
               var5 = mix(var5, var7.computeIfAbsent(var4.get(var8), var2x -> System.identityHashCode(var1.apply((BlockState)var3.valueFor(var2x)))));
            }
         } else {
            int[] var9 = new int[var3.getSize()];

            for (int var10 = 0; var10 < var9.length; var10++) {
               var9[var10] = System.identityHashCode(var1.apply((BlockState)var3.valueFor(var10)));
            }

            for (int var11 = 0; var11 < var4.getSize(); var11++) {
               var5 = mix(var5, var9[var4.get(var11)]);
            }
         }

         return var5;
      }
   }

   private static long mix(long var0, long var2) {
      return (var0 ^ var2) * -7046029254386353131L + 1L;
   }

   boolean fromDisk() {
      return this.id == 0;
   }

   boolean fresh() {
      return this.generation == Blast.generation;
   }

   ChunkPos pos() {
      return new ChunkPos(this.x, this.z);
   }

   int maxY() {
      return this.minY + (this.sections << 4);
   }

   BlockState get(int var1, int var2, int var3) {
      if (this.ruined) {
         if (this.old != null) {
            BlockState var4 = this.old.oldState(var1, var2, var3, this.minY);
            if (var4 != null) {
               return var4;
            }
         }

         BlockState var5 = this.raw(var1, var2, var3);
         return var5.getBlock() instanceof BaseFireBlock || !var5.getFluidState().isEmpty() && !var5.getFluidState().isSource() ? AIR : var5;
      } else {
         return this.raw(var1, var2, var3);
      }
   }

   BlockState raw(int var1, int var2, int var3) {
      int var4 = var2 - this.minY >> 4;
      if (var4 >= 0 && var4 < this.sections) {
         return this.states[var4] == null ? AIR : (BlockState)this.states[var4].get(var1, var2 & 15, var3);
      } else {
         return AIR;
      }
   }

   ChunkShot.Sec props(int var1, Blast.PropsView var2) {
      ChunkShot.Sec var3 = this.props.get(var1);
      if (var3 != null) {
         return var3;
      } else {
         PalettedContainer var4 = this.states[var1];
         if (this.ruined || var4 != null && var4.data.palette() instanceof GlobalPalette) {
            Blast.Props[] var11 = new Blast.Props[4096];
            int var12 = this.minY + (var1 << 4);

            for (int var13 = 0; var13 < 16; var13++) {
               for (int var8 = 0; var8 < 16; var8++) {
                  for (int var9 = 0; var9 < 16; var9++) {
                     var11[var13 << 8 | var8 << 4 | var9] = var2.get(this.get(var9, var12 + var13, var8));
                  }
               }
            }

            var3 = new ChunkShot.Sec((BitStorage)null, (Blast.Props[])null, var11);
         } else if (var4 == null) {
            var3 = new ChunkShot.Sec(new ZeroBitStorage(4096), new Blast.Props[]{var2.get(AIR)}, (Blast.Props[])null);
         } else {
            Palette var5 = var4.data.palette();
            Blast.Props[] var6 = new Blast.Props[var5.getSize()];

            for (int var7 = 0; var7 < var6.length; var7++) {
               var6[var7] = var2.get((BlockState)var5.valueFor(var7));
            }

            var3 = new ChunkShot.Sec(var4.data.storage(), var6, (Blast.Props[])null);
         }

         return this.props.compareAndSet(var1, (ChunkShot.Sec)null, var3) ? var3 : this.props.get(var1);
      }
   }

   boolean mayHave(int var1, Predicate<BlockState> var2) {
      if (var1 < 0 || var1 >= this.sections) {
         return false;
      } else if (this.ruined && this.old != null && this.old.anyOld(var1, var2)) {
         return true;
      } else {
         return this.states[var1] == null ? var2.test(AIR) : this.states[var1].maybeHas(var2);
      }
   }

   static final class Sec {
      @Nullable
      private final BitStorage storage;
      @Nullable
      private final Blast.Props[] local;
      @Nullable
      private final Blast.Props[] full;

      Sec(@Nullable BitStorage var1, @Nullable Blast.Props[] var2, @Nullable Blast.Props[] var3) {
         this.storage = var1;
         this.local = var2;
         this.full = var3;
      }

      Blast.Props get(int var1) {
         return this.full != null ? this.full[var1] : this.local[this.storage.get(var1)];
      }
   }
}
