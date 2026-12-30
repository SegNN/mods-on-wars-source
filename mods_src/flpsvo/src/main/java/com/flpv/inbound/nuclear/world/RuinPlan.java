package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.compat.DhUpdates;
import com.flpv.inbound.compat.SableTerrain;
import com.flpv.inbound.grid.GridLights;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.flash.FlashSync;
import com.flpv.inbound.util.Palettes;
import com.flpv.inbound.util.Terrain;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.HashCommon;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainer.Strategy;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.lighting.ChunkSkyLightSources;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.phys.shapes.Shapes;
import org.jetbrains.annotations.Nullable;

public final class RuinPlan {
   public static final Types[] HEIGHTMAP_TYPES = new Types[]{Types.MOTION_BLOCKING, Types.MOTION_BLOCKING_NO_LEAVES, Types.OCEAN_FLOOR, Types.WORLD_SURFACE};
   static final int SKY = HEIGHTMAP_TYPES.length;
   static final int SECTION_SHIFT = 12;
   static final int STATE_SHIFT = 20;
   static final int STATE_MASK = 1023;
   static final int LIGHT = 1073741824;
   static final int SLOW = Integer.MIN_VALUE;
   static final int MAX_STATES = 1024;
   private static final int FLUID_TICKS = 64;
   private static final int[] NONE = new int[0];
   private static final long[] NO_LONGS = new long[0];
   private static final BlockState[] NO_STATES = new BlockState[0];
   static final RuinPlan EMPTY = new RuinPlan(
      NONE,
      NO_LONGS,
      NO_STATES,
      NO_STATES,
      NONE,
      NONE,
      NO_LONGS,
      (long[])null,
      (long[])null,
      (LongArrayList)null,
      (List<BlockState>)null,
      (RuinContext)null,
      NO_LONGS,
      (ScorchedBiomes.Cells)null
   );
   static final long[] PHASES = new long[5];
   static long slowestWorldNanos;
   static long slowestWorldChunk;
   static int slowestWorldCells;
   @Nullable
   static BlockState slowestWorldBlock;
   static long slowestWorldBlockNanos;
   static long slowestWorldDhNanos;
   private final int[] heights;
   private final long[] lightAt;
   @Nullable
   private final long[] prints;
   @Nullable
   private final long[] normals;
   private final int[] cells;
   private final long[] oldHashes;
   private final BlockState[] states;
   private final BlockState[] olds;
   @Nullable
   private final RuinContext ctx;
   private final long[] fluidTicks;
   private final int[] fires;
   private final LongArrayList outside;
   private final List<BlockState> outsideState;
   @Nullable
   private final ScorchedBiomes.Cells biomes;
   @Nullable
   private int[] flash;
   @Nullable
   private int[] blown;
   @Nullable
   private int[] fireKeys;
   @Nullable
   private long[] sectionBits;
   static final int KEY_MASK = 1048575;
   static final int EDGE = 2;
   private static final int FLUID_DELAY = 5;
   @Nullable
   private int[] oldTops;
   private static final ThreadLocal<FriendlyByteBuf> COPY_BUFFER = ThreadLocal.withInitial(() -> new FriendlyByteBuf(Unpooled.buffer(16384)));

   static RuinPlan nothing(@Nullable RuinContext var0, @Nullable ScorchedBiomes.Cells var1) {
      return var0 == null && var1 == null
         ? EMPTY
         : new RuinPlan(
            NONE,
            NO_LONGS,
            NO_STATES,
            NO_STATES,
            NONE,
            NONE,
            NO_LONGS,
            (long[])null,
            (long[])null,
            (LongArrayList)null,
            (List<BlockState>)null,
            var0,
            NO_LONGS,
            var1
         );
   }

   RuinPlan(
      int[] var1,
      long[] var2,
      BlockState[] var3,
      BlockState[] var4,
      int[] var5,
      int[] var6,
      long[] var7,
      @Nullable long[] var8,
      @Nullable long[] var9,
      LongArrayList var10,
      List<BlockState> var11,
      @Nullable RuinContext var12,
      long[] var13,
      @Nullable ScorchedBiomes.Cells var14
   ) {
      this.biomes = var14;
      this.olds = var4;
      this.ctx = var12;
      this.fluidTicks = var13;
      this.prints = var8;
      this.normals = var9;
      this.heights = var6;
      this.lightAt = var7;
      this.cells = var1;
      this.oldHashes = var2;
      this.states = var3;
      this.fires = var5;
      this.outside = var10;
      this.outsideState = var11;
   }

   void flash(int[] var1) {
      this.flash = var1;
   }

   public int[] flash() {
      return this.flash == null ? NONE : this.flash;
   }

   void blown(int[] var1) {
      Arrays.sort(var1);
      this.blown = var1;
   }

   boolean isBlown(int var1) {
      return this.blown != null && Arrays.binarySearch(this.blown, var1) >= 0;
   }

   boolean hasFire(int var1) {
      int[] var2 = this.fireKeys;
      if (var2 == null) {
         var2 = new int[this.fires.length];

         for (int var3 = 0; var3 < var2.length; var3++) {
            var2[var3] = this.fires[var3] & 1048575;
         }

         Arrays.sort(var2);
         this.fireKeys = var2;
      }

      return Arrays.binarySearch(var2, var1) >= 0;
   }

   private int find(int var1) {
      int var2 = 0;
      int var3 = this.cells.length - 1;

      while (var2 <= var3) {
         int var4 = var2 + var3 >>> 1;
         int var5 = this.cells[var4] & 1048575;
         if (var5 < var1) {
            var2 = var4 + 1;
         } else {
            if (var5 <= var1) {
               return var4;
            }

            var3 = var4 - 1;
         }
      }

      return -1;
   }

   BlockState beforeFlash(int var1, BlockState var2) {
      if (var2.getBlock() instanceof BaseFireBlock && this.hasFire(var1)) {
         var2 = Blocks.AIR.defaultBlockState();
      }

      int var3 = this.find(var1);
      return var3 >= 0 && var2 == this.states[this.cells[var3] >>> 20 & 1023] ? this.olds[var3] : var2;
   }

   boolean touches(int var1) {
      long[] var2 = this.sectionBits;
      if (var2 == null) {
         int var3 = 0;

         for (int var7 : this.cells) {
            var3 = Math.max(var3, section(var7));
         }

         for (int var17 : this.fires) {
            var3 = Math.max(var3, section(var17));
         }

         var2 = new long[(var3 >> 6) + 1];

         for (int var18 : this.cells) {
            set(var2, section(var18));
         }

         for (int var19 : this.fires) {
            set(var2, section(var19));
         }

         this.sectionBits = var2;
      }

      return var1 >= 0 && var1 >> 6 < var2.length && bit(var2, var1);
   }

   void unflash(PalettedContainer<BlockState>[] var1, int var2, int[] var3, @Nullable int[] var4) {
      BlockState var5 = Blocks.AIR.defaultBlockState();
      int[] var6 = new int[256];
      Arrays.fill(var6, Integer.MIN_VALUE);

      for (int var10 : this.fires) {
         int var11 = var10 & 0xFF;
         var6[var11] = Math.max(var6[var11], var2 + (section(var10) << 4) + (var10 >> 8 & 15));
         PalettedContainer var12 = var1[section(var10)];
         if (var12 != null && ((BlockState)var12.get(var10 & 15, var10 >> 8 & 15, var10 >> 4 & 15)).getBlock() instanceof BaseFireBlock) {
            var12.getAndSetUnchecked(var10 & 15, var10 >> 8 & 15, var10 >> 4 & 15, var5);
         }
      }

      for (int var13 = 0; var13 < this.cells.length; var13++) {
         int var14 = this.cells[var13];
         int var15 = section(var14);
         int var16 = var14 & 0xFF;
         var6[var16] = Math.max(var6[var16], var2 + (var15 << 4) + (var14 >> 8 & 15));
         PalettedContainer var17 = var1[var15];
         BlockState var18 = var17 == null ? var5 : (BlockState)var17.get(var14 & 15, var14 >> 8 & 15, var14 >> 4 & 15);
         if (var18 == this.states[var14 >>> 20 & 1023]) {
            if (var17 == null) {
               if (this.olds[var13].isAir()) {
                  continue;
               }

               var1[var15] = var17 = new PalettedContainer(Block.BLOCK_STATE_REGISTRY, var5, Strategy.SECTION_STATES);
            }

            var17.getAndSetUnchecked(var14 & 15, var14 >> 8 & 15, var14 >> 4 & 15, this.olds[var13]);
         }
      }

      rescanCopy(var1, var2, var3, var4, var6);
   }

   static boolean unfire(PalettedContainer<BlockState>[] var0, boolean[] var1, int var2, int[] var3, @Nullable int[] var4) {
      BlockState var5 = Blocks.AIR.defaultBlockState();
      int[] var6 = new int[256];
      Arrays.fill(var6, Integer.MIN_VALUE);
      boolean var7 = false;

      for (int var8 = 0; var8 < var0.length; var8++) {
         PalettedContainer var9 = var0[var8];
         if (var9 != null && var1[var8]) {
            for (int var10 = 0; var10 < 4096; var10++) {
               int var11 = var10 & 15;
               int var12 = var10 >> 8;
               int var13 = var10 >> 4 & 15;
               if (((BlockState)var9.get(var11, var12, var13)).getBlock() instanceof BaseFireBlock) {
                  var9.getAndSetUnchecked(var11, var12, var13, var5);
                  var6[var13 << 4 | var11] = Math.max(var6[var13 << 4 | var11], var2 + (var8 << 4) + var12);
                  var7 = true;
               }
            }
         }
      }

      if (var7) {
         rescanCopy(var0, var2, var3, var4, var6);
      }

      return var7;
   }

   private static void rescanCopy(PalettedContainer<BlockState>[] var0, int var1, int[] var2, @Nullable int[] var3, int[] var4) {
      for (int var5 = 0; var5 < 256; var5++) {
         int var6 = var4[var5];
         if (var6 != Integer.MIN_VALUE) {
            int var7 = var5 & 15;
            int var8 = var5 >> 4;

            for (int var9 = 0; var9 < HEIGHTMAP_TYPES.length; var9++) {
               int var10 = var9 * 256 + var5;
               if (var2[var10] - 1 <= var6) {
                  int var11 = var6;

                  while (var11 >= var1 && !Blast.SERVER.get(copyState(var0, var1, var7, var11, var8)).opaque(var9)) {
                     var11--;
                  }

                  var2[var10] = var11 + 1;
               }
            }

            if (var3 != null && var3[var5] <= var6 + 1) {
               int var14 = var1 - 1;
               BlockState var15 = copyState(var0, var1, var7, var6 + 1, var8);

               for (int var16 = var6; var16 >= var1 - 1; var16--) {
                  BlockState var12 = copyState(var0, var1, var7, var16, var8);
                  Blast.Props var13 = Blast.SERVER.get(var12);
                  if (var13.lightBlock() != 0 || Shapes.faceShapeOccludes(Blast.SERVER.get(var15).occludeDown(), var13.occludeUp())) {
                     var14 = var16 + 1;
                     break;
                  }

                  var15 = var12;
               }

               var3[var5] = var14;
            }
         }
      }
   }

   private static BlockState copyState(PalettedContainer<BlockState>[] var0, int var1, int var2, int var3, int var4) {
      int var5 = var3 - var1 >> 4;
      return var3 >= var1 && var5 < var0.length && var0[var5] != null ? (BlockState)var0[var5].get(var2, var3 & 15, var4) : Blocks.AIR.defaultBlockState();
   }

   static BlockState normal(BlockState var0) {
      BlockState var1 = GridLights.lit(var0);
      return var1 != null ? var1 : var0;
   }

   static long mix(long var0, BlockState var2) {
      return mixNormal(var0, normal(var2));
   }

   static long mixNormal(long var0, BlockState var2) {
      return (var0 ^ System.identityHashCode(var2)) * -7046029254386353131L + 1L;
   }

   @Nullable
   public String differs(RuinPlan var1) {
      int var2 = 1048575;
      TreeMap<Integer, String> var3 = new TreeMap<>();
      TreeMap<Integer, String> var4 = new TreeMap<>();

      for (int var5 = 0; var5 < this.cells.length; var5++) {
         var3.put(this.cells[var5] & var2, this.olds[var5] + "→" + this.states[this.cells[var5] >>> 20 & 1023]);
      }

      for (int var14 = 0; var14 < var1.cells.length; var14++) {
         var4.put(var1.cells[var14] & var2, var1.olds[var14] + "→" + var1.states[var1.cells[var14] >>> 20 & 1023]);
      }

      int var15 = 0;
      StringBuilder var6 = new StringBuilder();
      TreeSet<Integer> var7 = new TreeSet<>(var3.keySet());
      var7.addAll(var4.keySet());

      for (int var9 : var7) {
         if (!Objects.equals(var3.get(var9), var4.get(var9)) && var15++ < 4) {
            var6.append(" [x ")
               .append(var9 & 15)
               .append(" y ")
               .append((section(var9) << 4) + (var9 >> 8 & 15))
               .append(" z ")
               .append(var9 >> 4 & 15)
               .append(": ")
               .append((String)var3.get(var9))
               .append(" | ")
               .append((String)var4.get(var9))
               .append(']');
         }
      }

      TreeSet var16 = new TreeSet();
      TreeSet var17 = new TreeSet();

      for (int var13 : this.fires) {
         var16.add(var13 & var2);
      }

      for (int var24 : var1.fires) {
         var17.add(var24 & var2);
      }

      TreeSet var19 = new TreeSet(var16);
      TreeSet var21 = new TreeSet(var17);
      var19.removeAll(var17);
      var21.removeAll(var16);
      if (!var19.isEmpty() || !var21.isEmpty()) {
         var6.append(" fires ")
            .append(var16.size())
            .append(" | ")
            .append(var17.size())
            .append(", only left ")
            .append(var19.size())
            .append(", only right ")
            .append(var21.size());
      }

      boolean var23 = !Arrays.equals(this.heights, var1.heights);
      if (var23) {
         var6.append(" heightmaps differ (").append(this.heights.length).append(" | ").append(var1.heights.length).append(')');
      }

      boolean var25 = this.biomes == null ? var1.biomes != null : !this.biomes.same(var1.biomes);
      if (var25) {
         var6.append(" biomes ").append(this.biomes).append(" | ").append(var1.biomes);
      }

      return var15 == 0 && var19.isEmpty() && var21.isEmpty() && !var23 && !var25 ? null : var15 + " cells" + var6;
   }

   public int neighbourRadius(ServerLevel var1, LevelChunk var2) {
      byte var3 = 0;
      MutableBlockPos var4 = new MutableBlockPos();
      int var5 = var2.getPos().getMinBlockX();
      int var6 = var2.getPos().getMinBlockZ();
      int var7 = var2.getMinBuildHeight();

      for (int var11 : this.cells) {
         if ((var11 & -2147483648) != 0) {
            BlockState var12 = var2.getBlockState(at(var4, var11, var5, var6, var7));
            if (var12.hasBlockEntity() && !"minecraft".equals(BuiltInRegistries.BLOCK.getKey(var12.getBlock()).getNamespace())) {
               return 2;
            }

            int var13 = var11 & 15;
            int var14 = var11 >> 4 & 15;
            if (var13 < 2 || var13 > 13 || var14 < 2 || var14 > 13) {
               var3 = 1;
            }
         }
      }

      return var3 <= 0 && !SableTerrain.watched(var1, var2) ? 0 : 1;
   }

   public boolean needsNeighbours(ServerLevel var1, LevelChunk var2) {
      return this.neighbourRadius(var1, var2) > 0;
   }

   public int waitsNeighbours(ServerLevel var1, LevelChunk var2) {
      int var3 = this.neighbourRadius(var1, var2);
      return var3 > 0 && !NuclearTickets.neighbourhoodLoaded(var1, var2.getPos(), var3) ? var3 : 0;
   }

   public int fluidTickCount() {
      return this.fluidTicks.length;
   }

   public int maxFluidTicksPerSecond() {
      Int2IntOpenHashMap var1 = new Int2IntOpenHashMap();
      int var2 = 0;

      for (int var3 = 0; var3 < this.fluidTicks.length; var3++) {
         long var4 = this.fluidTicks[var3];
         int var6 = (fluidDelay(var3, BlockPos.getX(var4), BlockPos.getY(var4), BlockPos.getZ(var4)) - 5) / 20;
         var2 = Math.max(var2, var1.addTo(var6, 1) + 1);
      }

      return var2;
   }

   private static int fluidDelay(int var0, int var1, int var2, int var3) {
      return 5 + 20 * (var0 / 64) + (int)(RuinPlanner.hash(var1, var2, var3, 37) * 20.0);
   }

   public int fireCount() {
      return this.fires.length;
   }

   public int changedBlocks() {
      return this.cells.length;
   }

   public boolean recolours() {
      return this.biomes != null;
   }

   public List<S2C.NukeDebris.Piece> thrown(LevelChunk var1, int var2) {
      return this.debris(var1, var2).pieces();
   }

   public RuinPlan.Debris debris(LevelChunk var1, int var2) {
      if (this.cells.length != 0 && var2 > 0) {
         ChunkPos var3 = var1.getPos();
         int var4 = var3.getMinBlockX();
         int var5 = var3.getMinBlockZ();
         int var6 = var1.getMinBuildHeight();
         long var7 = var3.toLong() * -7046029254386353131L;
         int var9 = 1048575;
         RuinPlan var10 = this.flashOf(var1);
         int[] var11 = new int[var2];
         long[] var12 = new long[var2];
         int var13 = 0;
         int var14 = 0;

         for (int var15 = 0; var15 < this.cells.length; var15++) {
            int var16 = this.cells[var15];
            if (this.states[var16 >>> 20 & 1023].isAir()
               && !this.olds[var15].isAir()
               && this.olds[var15].getRenderShape() == RenderShape.MODEL
               && (var10 == null || var10.find(var16 & 1048575) < 0)) {
               var14++;
               long var17 = HashCommon.mix(var7 + (var16 & var9)) >>> 1;
               if (var13 != var2 || var17 < var12[var13 - 1]) {
                  int var19;
                  for (var19 = var13 < var2 ? var13++ : var13 - 1; var19 > 0 && var12[var19 - 1] > var17; var19--) {
                     var12[var19] = var12[var19 - 1];
                     var11[var19] = var11[var19 - 1];
                  }

                  var12[var19] = var17;
                  var11[var19] = var15;
               }
            }
         }

         MutableBlockPos var20 = new MutableBlockPos();
         ArrayList var21 = new ArrayList(var13);

         for (int var22 = 0; var22 < var13; var22++) {
            var21.add(new S2C.NukeDebris.Piece(at(var20, this.cells[var11[var22]], var4, var5, var6).immutable(), this.olds[var11[var22]]));
         }

         return new RuinPlan.Debris(var21, var14);
      } else {
         return RuinPlan.Debris.NONE;
      }
   }

   public long bytes() {
      return this == EMPTY
         ? 0L
         : 64L
            + 12L * this.cells.length
            + 8L * this.fluidTicks.length
            + 8L * this.oldHashes.length
            + 8L * this.states.length
            + 4L * this.fires.length
            + 4L * this.heights.length
            + 8L * this.lightAt.length
            + (this.prints == null ? 0L : 16L * this.prints.length)
            + (this.outside == null ? 0L : 16L * this.outside.size())
            + (this.biomes == null ? 0 : 96)
            + (this.flash == null ? 0L : 4L * this.flash.length)
            + (this.blown == null ? 0L : 4L * this.blown.length);
   }

   private static int section(int var0) {
      return var0 >>> 12 & 0xFF;
   }

   boolean current(LevelChunk var1, Detonation var2) {
      RuinPlan var3 = this.flashOf(var1);
      return this.current(var1, var3, var3 == null && FlashScorch.marked(var1, var2.id()));
   }

   @Nullable
   private RuinPlan flashOf(LevelChunk var1) {
      RuinPlan var2 = this.ctx == null ? null : this.ctx.flashed(var1.getPos().toLong());
      return var2 == this ? null : var2;
   }

   private boolean current(LevelChunk var1, @Nullable RuinPlan var2, boolean var3) {
      LevelChunkSection[] var4 = var1.getSections();
      int var5 = 0;

      while (var5 < this.cells.length) {
         int var6 = section(this.cells[var5]);
         if (var6 >= var4.length) {
            return false;
         }

         LevelChunkSection var7 = var4[var6];

         long var8;
         for (var8 = 0L; var5 < this.cells.length && section(this.cells[var5]) == var6; var5++) {
            int var10 = this.cells[var5];
            BlockState var11 = var7.getBlockState(var10 & 15, var10 >> 8 & 15, var10 >> 4 & 15);
            if (var2 != null) {
               var11 = var2.beforeFlash(var10 & 1048575, var11);
            } else if (var3 && fire(var11)) {
               var11 = Blocks.AIR.defaultBlockState();
            }

            var8 = mix(var8, var11);
         }

         if (var8 != this.oldHashes[var6]) {
            return false;
         }
      }

      return true;
   }

   private static boolean fire(BlockState var0) {
      return var0.getBlock() instanceof BaseFireBlock;
   }

   int applyToCopy(LevelChunkSection[] var1, boolean var2, Registry<Biome> var3, int var4) {
      int var5 = 0;

      while (var5 < this.cells.length) {
         int var6 = section(this.cells[var5]);
         if (var6 >= var1.length) {
            return -1;
         }

         LevelChunkSection var7 = var1[var6];

         long var8;
         for (var8 = 0L; var5 < this.cells.length && section(this.cells[var5]) == var6; var5++) {
            int var10 = this.cells[var5];
            var8 = mixNormal(var8, var7.getBlockState(var10 & 15, var10 >> 8 & 15, var10 >> 4 & 15));
         }

         if (var8 != this.oldHashes[var6]) {
            return -1;
         }
      }

      for (int var9 : this.cells) {
         var1[section(var9)].setBlockState(var9 & 15, var9 >> 8 & 15, var9 >> 4 & 15, this.states[var9 >>> 20 & 1023], false);
      }

      for (int var17 : var2 ? this.fires : NONE) {
         LevelChunkSection var18 = var1[section(var17)];
         if (var18.getBlockState(var17 & 15, var17 >> 8 & 15, var17 >> 4 & 15).isAir()) {
            var18.setBlockState(var17 & 15, var17 >> 8 & 15, var17 >> 4 & 15, this.states[var17 >>> 20 & 1023], false);
         }
      }

      return this.biomes == null ? 0 : ScorchedBiomes.write(var3, var1, var4, this.biomes);
   }

   public LevelChunkSection[] testAppliedCopy(ServerLevel var1, LevelChunk var2) {
      LevelChunkSection[] var3 = var2.getSections();
      LevelChunkSection[] var4 = new LevelChunkSection[var3.length];

      for (int var5 = 0; var5 < var3.length; var5++) {
         var4[var5] = copyOf(var3[var5]);
      }

      if (this != EMPTY && this.applyToCopy(var4, true, var1.registryAccess().registryOrThrow(Registries.BIOME), var2.getMinSection()) < 0) {
         throw new IllegalStateException("plan does not fit chunk " + var2.getPos());
      } else {
         return var4;
      }
   }

   public boolean sameBlocks(LevelChunk var1) {
      if (this.prints != null && this.normals != null) {
         LevelChunkSection[] var2 = var1.getSections();
         if (var2.length != this.prints.length) {
            return false;
         } else {
            for (int var3 = 0; var3 < var2.length; var3++) {
               if (ChunkShot.rawPrint(var2[var3]) != this.prints[var3] && ChunkShot.normalPrint(var2[var3]) != this.normals[var3]) {
                  return false;
               }
            }

            return true;
         }
      } else {
         return false;
      }
   }

   @Nullable
   BlockState oldState(int var1, int var2, int var3, int var4) {
      int var5 = var2 - var4 >> 4;
      if (var5 >= 0 && var5 < this.oldHashes.length && this.oldHashes[var5] != 0L) {
         int var6 = var5 << 12 | (var2 & 15) << 8 | var3 << 4 | var1;
         int var7 = 0;
         int var8 = this.cells.length - 1;

         while (var7 <= var8) {
            int var9 = var7 + var8 >>> 1;
            int var10 = this.cells[var9] & 1048575;
            if (var10 < var6) {
               var7 = var9 + 1;
            } else {
               if (var10 <= var6) {
                  return this.olds[var9];
               }

               var8 = var9 - 1;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   void forEachOld(Consumer<BlockState> var1) {
      for (BlockState var5 : this.olds) {
         var1.accept(var5);
      }
   }

   boolean anyOld(int var1, Predicate<BlockState> var2) {
      if (var1 >= 0 && var1 < this.oldHashes.length && this.oldHashes[var1] != 0L) {
         for (int var3 = 0; var3 < this.cells.length; var3++) {
            if (section(this.cells[var3]) == var1 && var2.test(this.olds[var3])) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   int[] oldTops(int var1) {
      int[] var2 = this.oldTops;
      if (var2 != null) {
         return var2;
      } else {
         var2 = new int[512];
         Arrays.fill(var2, Integer.MIN_VALUE);

         for (int var3 = 0; var3 < this.cells.length; var3++) {
            int var4 = this.cells[var3];
            int var5 = var4 & 0xFF;
            int var6 = var1 + (section(var4) << 4) + (var4 >> 8 & 15);
            BlockState var7 = this.olds[var3];
            if (!var7.isAir()) {
               var2[var5] = Math.max(var2[var5], var6);
            }

            if (Types.MOTION_BLOCKING_NO_LEAVES.isOpaque().test(var7)) {
               var2[256 + var5] = Math.max(var2[256 + var5], var6);
            }
         }

         return this.oldTops = var2;
      }
   }

   public boolean apply(ServerLevel var1, LevelChunk var2, Detonation var3, ColumnScar.Budget var4) {
      if (this == EMPTY) {
         RuinContext var11 = NuclearWorld.get(var1).ruinsIfKept(var3.id());
         if (FlashScorch.marked(var2, var3.id())) {
            RuinPlan var6 = var11 == null ? null : var11.flashed(var2.getPos().toLong());
            this.write(var1, var2, var4, System.nanoTime(), false, var6, var6 == null, false);
            FlashScorch.unmark(var2, var3.id());
         }

         if (var11 != null) {
            var11.finished(var2.getPos());
         }

         return true;
      } else {
         long var5 = System.nanoTime();
         RuinPlan var7 = this.flashOf(var2);
         boolean var8 = var7 == null && FlashScorch.marked(var2, var3.id());
         if (!this.current(var2, var7, var8)) {
            return false;
         } else {
            short[] var9 = new short[256];

            for (int var10 = 0; var10 < 256; var10++) {
               var9[var10] = (short)(var2.getHeight(Types.MOTION_BLOCKING, var10 & 15, var10 >> 4) + 1);
            }

            boolean var12 = this.biomes != null && ScorchedBiomes.write(var1, var2, this.biomes);
            if (this.cells.length <= 0 && this.fires.length <= 0 && this.outside == null && this.fluidTicks.length <= 0 && var7 == null && !var8) {
               if (var12) {
                  DhUpdates.mark(var1, var2.getPos(), var1.getGameTime());
               }
            } else {
               this.write(var1, var2, var4, var5, var7 == null && !var8 && this.cells.length > 0 && this.sameBlocks(var2), var7, var8, false);
            }

            if (this.ctx != null) {
               this.ctx.applied(var2, this, var9);
            }

            FlashScorch.unmark(var2, var3.id());
            if (this.ctx != null) {
               FlashSync.chars(var1, var2, var3, this.flash());
            }

            return true;
         }
      }
   }

   int applyFlash(ServerLevel var1, LevelChunk var2, Detonation var3, ColumnScar.Budget var4) {
      if (this != EMPTY && this.ctx != null) {
         long var5 = System.nanoTime();
         if (!this.current(var2, (RuinPlan)null, false)) {
            return -1;
         } else {
            boolean var7 = this.ctx.beforeFlash(var1, var2);
            boolean var8 = this.biomes != null && ScorchedBiomes.write(var1, var2, this.biomes);
            int var9 = 0;
            if (this.cells.length <= 0 && this.fires.length <= 0) {
               if (var8) {
                  DhUpdates.mark(var1, var2.getPos(), var1.getGameTime());
               }
            } else {
               var9 = this.write(var1, var2, var4, var5, this.cells.length > 0 && this.sameBlocks(var2), (RuinPlan)null, false, true);
            }

            this.ctx.flashed(var2, this, var7);
            if (var9 > 0) {
               FlashScorch.mark(var2, var3.id());
            }

            FlashSync.chars(var1, var2, var3, this.flash());
            return var9;
         }
      } else {
         return 0;
      }
   }

   private int write(ServerLevel var1, LevelChunk var2, ColumnScar.Budget var3, long var4, boolean var6, @Nullable RuinPlan var7, boolean var8, boolean var9) {
      PHASES[0] = PHASES[0] + (System.nanoTime() - var4);
      var4 = System.nanoTime();
      ChunkPos var10 = var2.getPos();
      int var11 = var10.getMinBlockX();
      int var12 = var10.getMinBlockZ();
      int var13 = var2.getMinBuildHeight();
      MutableBlockPos var14 = new MutableBlockPos();
      BlockState var15 = Blocks.AIR.defaultBlockState();
      LevelChunkSection[] var16 = var2.getSections();
      long[] var17 = new long[var16.length + 63 >> 6];
      long[] var18 = new long[var17.length];
      boolean var19 = var7 != null || var8;
      if (var3.ignites) {
      }

      boolean var20 = false;
      int var21 = (Integer)InboundConfig.SERVER.nukeMaxFires.get();
      boolean var22 = SableTerrain.present() && SableTerrain.watched(var1, var2);
      BlockState[] var23 = var22 ? new BlockState[this.cells.length] : null;
      LongArrayList var24 = null;
      int var25 = var3.layer.remove(var10.toLong());
      if (var8) {
         var3.fires = Math.max(0, var3.fires - var25);
      }

      for (int var26 = 0; var26 < this.cells.length; var26++) {
         int var27 = this.cells[var26];
         if ((var27 & -2147483648) == 0) {
            int var28 = section(var27);
            LevelChunkSection var29 = var16[var28];
            BlockState var30 = this.states[var27 >>> 20 & 1023];
            BlockState var31 = var29.getBlockState(var27 & 15, var27 >> 8 & 15, var27 >> 4 & 15);
            if (var19 && fire(var31)) {
               if (var30.isAir() && var20 && this.hasFire(var27 & 1048575)) {
                  continue;
               }

               if (var24 == null) {
                  var24 = new LongArrayList();
               }

               var24.add(at(var14, var27, var11, var12, var13).asLong());
               if (var7 != null && var7.counted(var27 & 1048575)) {
                  var3.fires = Math.max(0, var3.fires - 1);
               }
            }

            touch(var17, var18, var16, var28);
            var29.setBlockState(var27 & 15, var27 >> 8 & 15, var27 >> 4 & 15, var30, false);
            if (var23 != null) {
               var23[var26] = var31;
            }
         }
      }

      int var56 = 0;
      int var57 = 0;
      int[] var58 = this.fires.length != 0 && var20 ? new int[this.fires.length] : NONE;
      BlockState[] var59 = var58.length == 0 ? NO_STATES : new BlockState[var58.length];

      for (int var60 = 0; var60 < var58.length; var60++) {
         int var62 = this.fires[var60];
         int var32 = section(var62);
         LevelChunkSection var33 = var16[var32];
         BlockState var34 = this.states[var62 >>> 20 & 1023];
         BlockState var35 = var33.getBlockState(var62 & 15, var62 >> 8 & 15, var62 >> 4 & 15);
         if (!var35.isAir()) {
            if (!var19 || !fire(var35)) {
               continue;
            }

            if (var7 == null || !var7.counted(var62 & 1048575)) {
               var3.fires++;
            }

            if (var35 != var34) {
               touch(var17, var18, var16, var32);
               var33.setBlockState(var62 & 15, var62 >> 8 & 15, var62 >> 4 & 15, var34, false);
            }
         } else {
            if (var3.fires >= var21) {
               continue;
            }

            touch(var17, var18, var16, var32);
            var33.setBlockState(var62 & 15, var62 >> 8 & 15, var62 >> 4 & 15, var34, false);
            var56++;
            if (!var9 || !this.isBlown(var62 & 1048575)) {
               var3.fires++;
               if (var9) {
                  var25++;
               }
            }
         }

         var59[var57] = var35;
         var58[var57++] = var62;
      }

      if (var9 && var25 > 0) {
         var3.layer.put(var10.toLong(), var25);
      }

      LongArrayList var61 = null;
      ArrayList var63 = null;
      if (var19) {
         Heightmap var64 = var2.getOrCreateHeightmapUnprimed(Types.WORLD_SURFACE);

         for (int var36 : var7 != null ? var7.fires : fireCells(var16)) {
            int var37 = var36 & 1048575;
            int var38 = section(var36);
            if (var38 < var16.length) {
               LevelChunkSection var39 = var16[var38];
               BlockState var40 = var39.getBlockState(var36 & 15, var36 >> 8 & 15, var36 >> 4 & 15);
               if (fire(var40) && this.find(var37) < 0 && (!var20 || !this.hasFire(var37))) {
                  touch(var17, var18, var16, var38);
                  var39.setBlockState(var36 & 15, var36 >> 8 & 15, var36 >> 4 & 15, var15, false);
                  at(var14, var36, var11, var12, var13);
                  var64.update(var36 & 15, var14.getY(), var36 >> 4 & 15, var15);
                  if (var24 == null) {
                     var24 = new LongArrayList();
                  }

                  var24.add(var14.asLong());
                  if (var61 == null) {
                     var61 = new LongArrayList();
                     var63 = new ArrayList();
                  }

                  var61.add(var14.asLong());
                  var63.add(var40);
                  if (var7 != null && var7.counted(var37)) {
                     var3.fires = Math.max(0, var3.fires - 1);
                  }
               }
            }
         }
      }

      if (var22) {
         for (int var65 = 0; var65 < this.cells.length; var65++) {
            if (var23[var65] != null) {
               int var70 = this.cells[var65];
               at(var14, var70, var11, var12, var13);
               SableTerrain.changed(var1, var2, var14.getX(), var14.getY(), var14.getZ(), var23[var65], this.states[var70 >>> 20 & 1023]);
            }
         }

         for (int var66 = 0; var66 < var57; var66++) {
            at(var14, var58[var66], var11, var12, var13);
            SableTerrain.changed(var1, var2, var14.getX(), var14.getY(), var14.getZ(), var59[var66], this.states[var58[var66] >>> 20 & 1023]);
         }

         for (int var67 = 0; var61 != null && var67 < var61.size(); var67++) {
            var14.set(var61.getLong(var67));
            SableTerrain.changed(var1, var2, var14.getX(), var14.getY(), var14.getZ(), (BlockState)var63.get(var67), var15);
         }
      }

      ThreadedLevelLightEngine var68 = var1.getChunkSource().getLightEngine();

      for (int var71 = 0; var71 < var16.length; var71++) {
         if (bit(var17, var71)) {
            boolean var75 = var16[var71].hasOnlyAir();
            if (bit(var18, var71) != var75) {
               var68.updateSectionStatus(SectionPos.of(var10, var2.getSectionYFromSectionIndex(var71)), var75);
            }
         }
      }

      PHASES[1] = PHASES[1] + (System.nanoTime() - var4);
      var4 = System.nanoTime();
      if (!var6 || !this.setHeights(var2)) {
         this.rescanColumns(var2);
      }

      if (var56 > 0) {
         Heightmap var72 = var2.getOrCreateHeightmapUnprimed(Types.WORLD_SURFACE);

         for (int var76 = 0; var76 < var57; var76++) {
            if (var59[var76].isAir()) {
               int var79 = var58[var76];
               var72.update(var79 & 15, var13 + (section(var79) << 4) + (var79 >> 8 & 15), var79 >> 4 & 15, this.states[var79 >>> 20 & 1023]);
            }
         }
      }

      PHASES[2] = PHASES[2] + (System.nanoTime() - var4);
      var4 = System.nanoTime();
      ChunkHolder var73 = var1.getChunkSource().chunkMap.getVisibleChunkIfPresent(var10.toLong());
      List var77 = var73 == null ? List.of() : var1.getChunkSource().chunkMap.getPlayers(var10, false);
      boolean var80 = !var77.isEmpty();
      boolean var81 = var80 && var73.getTickingChunk() != null;
      if (var81) {
         for (int var89 : this.cells) {
            if ((var89 & -2147483648) == 0) {
               var73.blockChanged(at(var14, var89, var11, var12, var13));
            }
         }

         for (int var83 = 0; var61 != null && var83 < var61.size(); var83++) {
            var73.blockChanged(var14.set(var61.getLong(var83)));
         }
      }

      int var84 = var24 == null ? 0 : var24.size();
      long[] var86 = Arrays.copyOf(this.lightAt, this.lightAt.length + var56 + var84);
      int var88 = this.lightAt.length;

      for (int var90 = 0; var90 < var84; var90++) {
         var86[var88++] = var24.getLong(var90);
      }

      for (int var91 = 0; var91 < var57; var91++) {
         int var41 = var58[var91];
         BlockState var42 = this.states[var41 >>> 20 & 1023];
         at(var14, var41, var11, var12, var13);
         if (var59[var91].isAir()) {
            var86[var88++] = var14.asLong();
         }

         if (var81 && var59[var91] != var42) {
            var73.blockChanged(var14);
         }

         if (!var9) {
            var1.scheduleTick(var14.immutable(), var42.getBlock(), 30 + (int)(RuinPlanner.hash(var14.getX(), var14.getY(), var14.getZ(), 31) * 10.0));
         }
      }

      checkLight(var68, var10, var88 == var86.length ? var86 : Arrays.copyOf(var86, var88));

      for (int var92 = 0; var92 < this.fluidTicks.length; var92++) {
         var14.set(this.fluidTicks[var92]);
         if (Terrain.ready(var1, var14)) {
            BlockState var94 = var1.getBlockState(var14);
            if (!var94.getFluidState().isEmpty()) {
               var1.scheduleTick(var14.immutable(), var94.getFluidState().getType(), fluidDelay(var92, var14.getX(), var14.getY(), var14.getZ()));
            }
         }
      }

      PHASES[3] = PHASES[3] + (System.nanoTime() - var4);
      var4 = System.nanoTime();
      var2.setUnsaved(true);
      BlockState var93 = null;
      long var95 = 0L;

      for (int var46 : this.cells) {
         if ((var46 & -2147483648) != 0) {
            at(var14, var46, var11, var12, var13);
            BlockState var47 = var2.getBlockState(var14);
            long var48 = System.nanoTime();
            ColumnScar.replace(var1, var14, var47, this.states[var46 >>> 20 & 1023]);
            var48 = System.nanoTime() - var48;
            if (var48 > var95) {
               var95 = var48;
               var93 = var47;
            }
         }
      }

      if (var80 && !var81) {
         var2.setUnsaved(true);
      }

      long var96 = System.nanoTime();
      DhUpdates.mark(var1, var10, var1.getGameTime());
      long var98 = System.nanoTime() - var4;
      var96 = System.nanoTime() - var96;
      PHASES[4] = PHASES[4] + var98;
      if (var98 > slowestWorldNanos) {
         slowestWorldNanos = var98;
         slowestWorldChunk = var10.toLong();
         int var99 = 0;

         for (int var51 : this.cells) {
            if ((var51 & -2147483648) != 0) {
               var99++;
            }
         }

         slowestWorldCells = var99;
         slowestWorldBlock = var93;
         slowestWorldBlockNanos = var95;
         slowestWorldDhNanos = var96;
      }

      return var56;
   }

   private static void touch(long[] var0, long[] var1, LevelChunkSection[] var2, int var3) {
      if (!bit(var0, var3)) {
         set(var0, var3);
         if (var2[var3].hasOnlyAir()) {
            set(var1, var3);
         }
      }
   }

   private boolean counted(int var1) {
      return this.hasFire(var1) && !this.isBlown(var1);
   }

   private static int[] fireCells(LevelChunkSection[] var0) {
      IntArrayList var1 = new IntArrayList();

      for (int var2 = 0; var2 < var0.length; var2++) {
         LevelChunkSection var3 = var0[var2];
         if (!var3.hasOnlyAir() && Palettes.contains(var3.getStates(), RuinPlan::fire)) {
            for (int var4 = 0; var4 < 4096; var4++) {
               if (fire(var3.getBlockState(var4 & 15, var4 >> 8, var4 >> 4 & 15))) {
                  var1.add(var2 << 12 | var4);
               }
            }
         }
      }

      return var1.toIntArray();
   }

   private static void checkLight(LevelLightEngine var0, ChunkPos var1, long[] var2) {
      if (var2.length != 0) {
         MutableBlockPos var3 = new MutableBlockPos();

         for (long var7 : var2) {
            var0.checkBlock(var3.set(var7));
         }
      }
   }

   private boolean setHeights(LevelChunk var1) {
      ChunkSkyLightSources var2 = var1.getSkyLightSources();

      for (byte var3 = 0; var3 < this.heights.length; var3 += 3) {
         int var4 = this.heights[var3];
         int var5 = var4 >> 3;
         int var6 = var4 & 7;
         int var7 = var6 == SKY ? var2.get(var5) : var1.getOrCreateHeightmapUnprimed(HEIGHTMAP_TYPES[var6]).getFirstAvailable(var5 & 15, var5 >> 4);
         if (var7 != this.heights[var3 + 1]) {
            return false;
         }
      }

      for (byte var8 = 0; var8 < this.heights.length; var8 += 3) {
         int var9 = this.heights[var8];
         int var10 = var9 >> 3;
         int var11 = var9 & 7;
         if (var11 == SKY) {
            var2.set(var10, this.heights[var8 + 2]);
         } else {
            var1.getOrCreateHeightmapUnprimed(HEIGHTMAP_TYPES[var11]).setHeight(var10 & 15, var10 >> 4, this.heights[var8 + 2]);
         }
      }

      return true;
   }

   private void rescanColumns(LevelChunk var1) {
      int var2 = var1.getMinBuildHeight();
      int[] var3 = new int[256];
      Arrays.fill(var3, Integer.MIN_VALUE);

      for (int var7 : this.cells) {
         if ((var7 & -2147483648) == 0) {
            int var8 = var2 + (section(var7) << 4) + (var7 >> 8 & 15);
            if (var8 > var3[var7 & 0xFF]) {
               var3[var7 & 0xFF] = var8;
            }
         }
      }

      ChunkSkyLightSources var22 = var1.getSkyLightSources();
      Heightmap[] var23 = new Heightmap[HEIGHTMAP_TYPES.length];

      for (int var24 = 0; var24 < var23.length; var24++) {
         var23[var24] = var1.getOrCreateHeightmapUnprimed(HEIGHTMAP_TYPES[var24]);
      }

      int var25 = var1.getPos().getMinBlockX();
      int var26 = var1.getPos().getMinBlockZ();
      MutableBlockPos var27 = new MutableBlockPos();
      MutableBlockPos var9 = new MutableBlockPos();

      for (int var10 = 0; var10 < 256; var10++) {
         int var11 = var3[var10];
         if (var11 != Integer.MIN_VALUE) {
            int var12 = var10 & 15;
            int var13 = var10 >> 4;
            int var14 = var25 + var12;
            int var15 = var26 + var13;
            int var16 = 0;

            for (int var17 = 0; var17 < var23.length; var17++) {
               if (var23[var17].getFirstAvailable(var12, var13) <= var11 + 1) {
                  var16 |= 1 << var17;
               }
            }

            boolean var28 = var22.get(var10) <= var11 + 1;
            BlockState var18 = var1.getBlockState(var27.set(var14, var11 + 1, var15));

            for (int var19 = var11; var19 >= var2 - 1 && (var16 != 0 || var28); var19--) {
               BlockState var20 = var1.getBlockState(var9.set(var14, var19, var15));

               for (int var21 = 0; var16 != 0 && var21 < var23.length; var21++) {
                  if ((var16 & 1 << var21) != 0 && var19 >= var2 && HEIGHTMAP_TYPES[var21].isOpaque().test(var20)) {
                     var23[var21].setHeight(var12, var13, var19 + 1);
                     var16 &= ~(1 << var21);
                  }
               }

               if (var28) {
                  var27.set(var14, var19 + 1, var15);
                  if (var20.getLightBlock(var1, var9) != 0
                     || Shapes.faceShapeOccludes(LightEngine.getOcclusionShape(var1, var27, var18, Direction.DOWN), LightEngine.getOcclusionShape(var1, var9, var20, Direction.UP))) {
                     var22.set(var10, var19 + 1);
                     var28 = false;
                  }
               }

               var18 = var20;
            }

            for (int var29 = 0; var29 < var23.length; var29++) {
               if ((var16 & 1 << var29) != 0) {
                  var23[var29].setHeight(var12, var13, var2);
               }
            }

            if (var28) {
               var22.set(var10, var2 - 1);
            }
         }
      }
   }

   private static boolean vanilla(@Nullable Object var0, Class<?> var1) {
      return var0 == null || var0.getClass() == var1;
   }

   public int outsideCount() {
      return this.outside == null ? 0 : this.outside.size();
   }

   public long outsidePos(int var1) {
      return this.outside.getLong(var1);
   }

   public BlockState outsideState(int var1) {
      return this.outsideState.get(var1);
   }

   public static void placeLog(ServerLevel var0, long var1, BlockState var3) {
      MutableBlockPos var4 = new MutableBlockPos().set(var1);
      if (Terrain.ready(var0, var4) && NuclearTickets.aroundLoaded(var0, var4)) {
         var4.setY(var0.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var4.getX(), var4.getZ()));
         BlockState var5 = var0.getBlockState(var4);
         if (var5.canBeReplaced()) {
            ColumnScar.replace(var0, var4, var5, var3);
         }
      }
   }

   static LevelChunkSection copyOf(LevelChunkSection var0) {
      return new LevelChunkSection(copyStates(var0.getStates()), var0.getBiomes());
   }

   static PalettedContainer<BlockState> copyStates(PalettedContainer<BlockState> var0) {
      FriendlyByteBuf var1 = COPY_BUFFER.get();
      var1.clear();
      var0.write(var1);
      PalettedContainer var2 = new PalettedContainer(Block.BLOCK_STATE_REGISTRY, Blocks.AIR.defaultBlockState(), Strategy.SECTION_STATES);
      var2.read(var1);
      return var2;
   }

   private static boolean bit(long[] var0, int var1) {
      return (var0[var1 >> 6] & 1L << (var1 & 63)) != 0L;
   }

   private static void set(long[] var0, int var1) {
      var0[var1 >> 6] = var0[var1 >> 6] | 1L << (var1 & 63);
   }

   private static MutableBlockPos at(MutableBlockPos var0, int var1, int var2, int var3, int var4) {
      return var0.set(var2 + (var1 & 15), var4 + (section(var1) << 4) + (var1 >> 8 & 15), var3 + (var1 >> 4 & 15));
   }

   public record Debris(List<S2C.NukeDebris.Piece> pieces, int removed) {
      static final RuinPlan.Debris NONE = new RuinPlan.Debris(List.of(), 0);
   }
}
