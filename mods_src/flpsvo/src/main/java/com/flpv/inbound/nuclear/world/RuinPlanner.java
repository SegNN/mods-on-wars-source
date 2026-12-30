package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.model.Fragility;
import com.flpv.inbound.nuclear.model.WorldNoise;
import com.flpv.inbound.registry.ModBlocks;
import com.google.common.collect.UnmodifiableIterator;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.locks.LockSupport;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import org.jetbrains.annotations.Nullable;

public final class RuinPlanner {
   static final double STRIP_PSI = 8.0;
   static final double BURN_Q = 15.0;
   static final double CHAR_Q = 30.0;
   static final double PLANT_Q = 6.0;
   static final double STRIP_BETA = 0.25;
   static final double BURN_BETA = 0.35;
   static final double CHAR_BETA = 0.45;
   static final double PLANT_BETA = 0.4;
   static final double DEAD_BUSH = 0.08;
   private static final int LAYER_BURN = 1;
   private static final int LAYER_CHAR = 2;
   private static final int LAYER_STRIP = 3;
   private static final int LAYER_PLANT = 4;
   private static final int LAYER_BIOME = 5;
   private static final double SMOOTH = 0.8;
   private static final double GRAIN = 0.6;
   private static final double MAX_INCIDENCE = 2.5;
   private static final double LOW_SUN = 0.1;
   private static final int SLOPE_REACH = 2;
   private static final double EDGE_FADE = 0.2;
   public static final int REACH = 2;
   private static final BlockState AIR = Blocks.AIR.defaultBlockState();
   private static final BlockState[] STONE_RUBBLE = new BlockState[]{
      Blocks.GRAVEL.defaultBlockState(), Blocks.COBBLESTONE.defaultBlockState(), Blocks.ANDESITE.defaultBlockState(), Blocks.GRAVEL.defaultBlockState(), Blocks.TUFF.defaultBlockState()
   };
   private static final BlockState[] WOOD_RUBBLE = new BlockState[]{
      Blocks.COARSE_DIRT.defaultBlockState(), Blocks.GRAVEL.defaultBlockState(), Blocks.COARSE_DIRT.defaultBlockState(), Blocks.ROOTED_DIRT.defaultBlockState()
   };
   private static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
   private static final BlockState COARSE_DIRT = Blocks.COARSE_DIRT.defaultBlockState();
   private static final BlockState PODZOL = Blocks.PODZOL.defaultBlockState();
   private static final BlockState DEAD_BUSH_STATE = Blocks.DEAD_BUSH.defaultBlockState();
   private static final BlockState WATER = Blocks.WATER.defaultBlockState();
   private static final BlockState FIRE = Blocks.FIRE.defaultBlockState();
   private static final BlockState SOUL_FIRE = Blocks.SOUL_FIRE.defaultBlockState();
   private static final BlockState[] SNOWY_GROUND = new BlockState[]{Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.PODZOL.defaultBlockState(), Blocks.MYCELIUM.defaultBlockState()};
   private static final Direction[] DIRECTIONS = Direction.values();
   private static final Direction[] FIRE_FACE_DIRS = new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.UP};
   private static final BooleanProperty[] FIRE_FACES = new BooleanProperty[]{
      BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH, BlockStateProperties.WEST, BlockStateProperties.UP
   };
   private static int ownStates = -1;
   static final double BLOWN_KEEP = 0.5;

   static void ensureOwnStates() {
      if (ownStates != Blast.generation) {
         ownStates = Blast.generation;

         for (BlockState var3 : STONE_RUBBLE) {
            Blast.ensure(var3);
         }

         for (BlockState var17 : WOOD_RUBBLE) {
            Blast.ensure(var17);
         }

         for (BlockState var18 : new BlockState[]{AIR, DIRT, COARSE_DIRT, PODZOL, DEAD_BUSH_STATE, WATER, ((Block)ModBlocks.TRINITITE.get()).defaultBlockState()}) {
            Blast.ensure(var18);
         }

         for (BlockState var19 : SNOWY_GROUND) {
            Blast.ensure(var19);
            Blast.ensure((BlockState)var19.setValue(BlockStateProperties.SNOWY, true));
         }

         UnmodifiableIterator var7 = Blocks.FIRE.getStateDefinition().getPossibleStates().iterator();

         while (var7.hasNext()) {
            BlockState var12 = (BlockState)var7.next();
            Blast.ensure(var12);
         }

         var7 = Blocks.SOUL_FIRE.getStateDefinition().getPossibleStates().iterator();

         while (var7.hasNext()) {
            BlockState var13 = (BlockState)var7.next();
            Blast.ensure(var13);
         }
      }
   }

   private RuinPlanner() {
   }

   static double hash(int var0, int var1, int var2, int var3) {
      int var4 = Mth.murmurHash3Mixer(Long.hashCode(BlockPos.asLong(var0, var1, var2)) * 31 + var3);
      return (var4 >>> 8) / 1.6777216E7;
   }

   static double grain(int var0, int var1, int var2, int var3) {
      return Fragility.inverse((hash(var0, var1, var2, var3) * 1.6777216E7 + 0.5) / 1.6777216E7);
   }

   private static double chance(WorldNoise var0, int var1, int var2, int var3, int var4) {
      return 0.8 * var0.at(var1 + 0.5, var2 + 0.5, var3) + 0.6 * grain(var1, 0, var2, var4);
   }

   private static boolean struck(double var0, double var2, double var4, WorldNoise var6, int var7, int var8, int var9, int var10) {
      return Fragility.possible(var0, var2, var4) && Fragility.hit(var0, var2, var4, chance(var6, var7, var8, var9, var10));
   }

   public static RuinPlan plan(ServerLevel var0, Detonation var1, LevelChunk var2) {
      return plan(var0, NuclearWorld.get(var0).ruins(var0, var1, var0.getGameTime()), var2);
   }

   public static RuinPlan planFresh(ServerLevel var0, Detonation var1, LevelChunk var2, boolean var3) {
      RuinContext var4 = new RuinContext(var0, var1);
      if (!var3) {
         return plan(var0, var4, var2);
      } else if (!var4.submit(var0, var2)) {
         throw new IllegalStateException("ruin background threads busy");
      } else {
         return await(var0, var4, var2);
      }
   }

   public static RuinPlan planFromDisk(ServerLevel var0, Detonation var1, LevelChunk var2) {
      return planFromDisk(var0, var1, var2, UnaryOperator.identity());
   }

   public static RuinPlan planFromDisk(ServerLevel var0, Detonation var1, LevelChunk var2, UnaryOperator<CompoundTag> var3) {
      RuinContext var4 = new RuinContext(var0, var1);
      ChunkPos var5 = var2.getPos();

      for (int var6 = -2; var6 <= 2; var6++) {
         for (int var7 = -2; var7 <= 2; var7++) {
            LevelChunk var8 = var0.getChunkSource().getChunkNow(var5.x + var6, var5.z + var7);
            if (var8 == null) {
               throw new IllegalStateException("neighbour " + (var5.x + var6) + ", " + (var5.z + var7) + " not loaded");
            }

            DiskShots.Read var9 = DiskShots.parse(
               var0, new ChunkPos(var5.x + var6, var5.z + var7), var3.apply(ChunkSerializer.write(var0, var8))
            );
            if (var9.skip() != null) {
               throw new IllegalStateException("chunk from disk not parsed: " + var9.skip());
            }

            var4.putDisk(var0, var9);
         }
      }

      return fromCachedDisk(var0, var4, var5);
   }

   private static RuinPlan fromCachedDisk(ServerLevel var0, RuinContext var1, ChunkPos var2) {
      RuinContext.Grid var3 = var1.cachedGridForTest(var0, var2);

      for (int var4 = -2; var4 <= 2; var4++) {
         for (int var5 = -2; var5 <= 2; var5++) {
            if (var3.at(var4, var5) == null || !var3.at(var4, var5).fromDisk()) {
               throw new IllegalStateException("window of " + var2 + " not from disk at " + var4 + ", " + var5);
            }
         }
      }

      return finish(var3, Collapse.solve(var3));
   }

   public static RuinPlan planWithWindow(ServerLevel var0, Detonation var1, LevelChunk var2, int[] var3) {
      RuinContext var4 = new RuinContext(var0, var1);
      long var5 = System.nanoTime() + 60000000000L;

      while (var4.requestWindow(var0, var2.getPos()) > 0) {
         if (System.nanoTime() > var5) {
            throw new IllegalStateException("window neighbours not read from disk within a minute");
         }

         LockSupport.parkNanos(1000000L);
      }

      var3[0] = var4.windowReads;
      var3[1] = var4.windowAbsent;
      if (!var4.submit(var0, var2)) {
         throw new IllegalStateException("ruin background threads busy");
      } else {
         return await(var0, var4, var2);
      }
   }

   public static RuinPlan testPlanOverFlash(ServerLevel var0, Detonation var1, LevelChunk var2, int var3) {
      RuinContext var4 = NuclearWorld.get(var0).ruins(var0, var1, var0.getGameTime());
      var4.dropShotsForTest();
      if (var3 == 0) {
         return plan(var0, var4, var2);
      } else if (var3 == 1) {
         if (!var4.submit(var0, var2)) {
            throw new IllegalStateException("ruin background threads busy");
         } else {
            return await(var0, var4, var2);
         }
      } else {
         ChunkPos var5 = var2.getPos();

         for (int var6 = -2; var6 <= 2; var6++) {
            for (int var7 = -2; var7 <= 2; var7++) {
               LevelChunk var8 = var0.getChunkSource().getChunkNow(var5.x + var6, var5.z + var7);
               if (var8 == null) {
                  throw new IllegalStateException("neighbour " + (var5.x + var6) + ", " + (var5.z + var7) + " not loaded");
               }

               DiskShots.Read var9 = DiskShots.parse(var0, var8.getPos(), ChunkSerializer.write(var0, var8));
               if (var9.skip() != null) {
                  throw new IllegalStateException("chunk from disk not parsed: " + var9.skip());
               }

               var4.putDisk(var0, var9);
            }
         }

         RuinPlan var10 = fromCachedDisk(var0, var4, var5);
         var4.dropShotsForTest();
         return var10;
      }
   }

   private static RuinPlan await(ServerLevel var0, RuinContext var1, LevelChunk var2) {
      long var3 = System.nanoTime() + 60000000000L;

      while (!var1.done(var2.getPos().toLong())) {
         if (System.nanoTime() > var3) {
            throw new IllegalStateException("background plan not ready within a minute");
         }

         LockSupport.parkNanos(1000000L);
      }

      RuinPlan var5 = var1.collect(var0, var2);
      if (var5 == null) {
         throw new IllegalStateException("background plan failed");
      } else {
         return var5;
      }
   }

   public static long[] timedParts(ServerLevel var0, Detonation var1, LevelChunk var2) {
      RuinContext var3 = NuclearWorld.get(var0).ruins(var0, var1, var0.getGameTime());
      RuinContext.Grid var4 = var3.grid(var0, var2.getPos(), false);
      long var5 = System.nanoTime();
      Collapse var7 = Collapse.solve(var4);
      long var8 = System.nanoTime();
      finish(var4, var7);
      return new long[]{var8 - var5, System.nanoTime() - var8};
   }

   public static RuinPlan testScorch(ServerLevel var0, Detonation var1, LevelChunk var2) {
      RuinContext var3 = NuclearWorld.get(var0).ruins(var0, var1, var0.getGameTime());
      RuinContext.Grid var4 = var3.grid(var0, var2.getPos(), false);
      return scorch(var3.scorchGrid(var0, var4.at(0, 0), Blast.SERVER));
   }

   public static double testPlantBreakPsi() {
      double var0 = 0.0;
      double var2 = 8.0;

      for (int var4 = 0; var4 < 40; var4++) {
         double var5 = (var0 + var2) / 2.0;
         if (Blast.reflected(var5) >= 6.8F) {
            var2 = var5;
         } else {
            var0 = var5;
         }
      }

      return var0;
   }

   public static boolean blastsReady(ServerLevel var0, Detonation var1, LevelChunk var2) {
      return blastsReady(var0, NuclearWorld.get(var0).ruins(var0, var1, var0.getGameTime()), var2);
   }

   static boolean blastsReady(ServerLevel var0, RuinContext var1, LevelChunk var2) {
      return !(Boolean)InboundConfig.SERVER.nukeBlockDamage.get() || var1.blastsReady(var0, var2.getPos());
   }

   static RuinPlan plan(ServerLevel var0, RuinContext var1, LevelChunk var2) {
      RuinContext.Grid var3 = var1.grid(var0, var2.getPos(), false);
      RuinPlan var4 = finish(var3, Collapse.solve(var3));
      var1.planned(var2.getPos());
      return var4;
   }

   static RuinPlan finish(RuinContext.Grid var0, Collapse var1) {
      Detonation var2 = var0.ctx().d;
      ChunkShot var3 = var0.at(0, 0);
      RuinPlanner.Sections var4 = new RuinPlanner.Sections(var3, var0.view());
      MutableBlockPos var5 = new MutableBlockPos();
      ObjectIterator var6 = var1.changes.long2ObjectEntrySet().iterator();

      while (var6.hasNext()) {
         Entry var7 = (Entry)var6.next();
         long var8 = var7.getLongKey();
         var4.set(BlockPos.getX(var8) & 15, BlockPos.getY(var8), BlockPos.getZ(var8) & 15, (BlockState)var7.getValue());
      }

      if (var0.fires()) {
         for (int var13 = 0; var13 < var1.leaves.size(); var13++) {
            var5.set(var1.leaves.getLong(var13));
            if (var2.psi(Vec3.atCenterOf(var5)) < 3.0 && var0.lit(var5) >= 10.0) {
               var4.fire(var5.getX(), var5.getY(), var5.getZ(), 1.0, 1.0);
            }
         }
      }

      double[] var14 = land(var0, var4, var1.ground, var1.removed, var1.wood, false);
      Blast var15 = var1.blast();
      if (var15 != null) {
         for (int var9 = 0; var9 < var15.trees().size(); var9++) {
            lay(var4, var15.trees().get(var9), var15.treeLogs().get(var9));
         }
      }

      for (int var16 = 0; var16 < 256; var16++) {
         if (var1.ground[var16] != Integer.MIN_VALUE) {
            snowy(var4, var16 & 15, var1.ground[var16], var16 >> 4);
         }
      }

      RuinContext var17 = var0.ctx();
      long[] var10 = var1.fluidTicks.toLongArray();
      int var11 = var3.x << 4;
      RuinPlan var12 = var4.finish(var17, var10, biomes(var0.ctx().noise, var1.ground, var14, var11, var3.z << 4));
      if (var12 != RuinPlan.EMPTY) {
         var12.flash(FlashFaces.chars(var0, var4));
      }

      return var12;
   }

   static RuinPlan scorch(RuinContext.Grid var0) {
      RuinPlanner.Sections var1 = new RuinPlanner.Sections(var0.at(0, 0), var0.view());
      return var1.finish(var0.ctx(), new long[0], groundPass(var0, var1, false));
   }

   static RuinPlan flash(RuinContext.Grid var0) {
      RuinPlanner.Sections var1 = new RuinPlanner.Sections(var0.at(0, 0), var0.view());
      RuinPlan var2 = var1.finish(var0.ctx(), new long[0], groundPass(var0, var1, true));
      if (var2 != RuinPlan.EMPTY) {
         var2.flash(FlashFaces.chars(var0, var1));
      }

      return var2;
   }

   @Nullable
   private static ScorchedBiomes.Cells groundPass(RuinContext.Grid var0, RuinPlanner.Sections var1, boolean var2) {
      ChunkShot var3 = var1.shot;
      int var4 = Integer.MAX_VALUE;

      for (int var5 = 0; var5 < 256; var5++) {
         if (var3.solid[var5] >= var1.minY) {
            var4 = Math.min(var4, var3.solid[var5]);
         }
      }

      int var9 = var4 == Integer.MAX_VALUE ? var1.minY : Math.max(var1.minY, var4 - 16);
      int[] var6 = new int[256];

      for (int var7 = 0; var7 < 256; var7++) {
         var6[var7] = groundOf(var1, var7 & 15, var7 >> 4, var9);
      }

      double[] var10 = land(var0, var1, var6, (int[])null, (int[])null, var2);

      for (int var8 = 0; var8 < 256; var8++) {
         if (var6[var8] != Integer.MIN_VALUE) {
            snowy(var1, var8 & 15, var6[var8], var8 >> 4);
         }
      }

      int var11 = var3.x << 4;
      return biomes(var0.ctx().noise, var6, var10, var11, var3.z << 4);
   }

   private static int groundOf(RuinPlanner.Sections var0, int var1, int var2, int var3) {
      for (int var4 = var0.sections - 1; var4 >= 0 && var0.minY + (var4 << 4) + 15 >= var3; var4--) {
         if (var0.shot.mayHave(var4, var0x -> !var0x.isAir())) {
            for (int var5 = var0.minY + (var4 << 4) + 15; var5 >= Math.max(var3, var0.minY + (var4 << 4)); var5--) {
               Blast.Props var6 = var0.props(var1, var5, var2);
               if (var6.bearing() && !var6.log()) {
                  return var5;
               }
            }
         }
      }

      return Integer.MIN_VALUE;
   }

   private static double[] land(RuinContext.Grid var0, RuinPlanner.Sections var1, int[] var2, @Nullable int[] var3, @Nullable int[] var4, boolean var5) {
      Detonation var6 = var0.ctx().d;
      WorldNoise var7 = var0.ctx().noise;
      boolean var8 = var0.blockDamage() && !var5;
      boolean var9 = var0.fires();
      int var10 = var1.chunkX << 4;
      int var11 = var1.chunkZ << 4;
      double[] var12 = new double[256];

      for (int var13 = 0; var13 < 256; var13++) {
         int var14 = var2[var13];
         if (var14 != Integer.MIN_VALUE) {
            int var15 = var13 & 15;
            int var16 = var13 >> 4;
            int var17 = var10 + var15;
            int var18 = var11 + var16;
            double var19 = var6.psi(new Vec3(var17 + 0.5, var14 + 1, var18 + 0.5));
            Vec3 var21 = new Vec3(var17 + 0.5, var14 + 0.5, var18 + 0.5);
            boolean var22 = var6.surface()
               && Math.hypot(var21.x - var6.burst().x, var21.z - var6.burst().z) < var6.fireballRadius() * 0.8
               && var21.y > var6.groundY() - var6.fireballRadius();
            double var23 = var0.lit(new BlockPos(var17, var14, var18));
            double var25 = var23 > 0.0
               ? var23 * incidence(var2, var15, var16, var14, var17, var18, var6.burst()) * edge(var17, var18, var6.burst(), var0.ctx().ruinRadius)
               : 0.0;
            var12[var13] = var22 ? var23 : var25;
            if (var8 && !var22 && var3 != null && var3[var13] >= 3) {
               rubble(var1, var15, var14, var16, var17, var18, var3[var13], var4[var13]);
            }

            if (var22) {
               if (var8) {
                  strip(var1, var15, var14, var16, var17, var18);
               }

               if (var23 >= 5.0) {
                  fireball(var1, var15, var14, var16);
               }
            } else {
               boolean var27 = ground(var1, var7, var15, var14, var16, var17, var18, var25, var19, var8);
               plants(var1, var7, var15, var14, var16, var17, var18, var25, var27);
               if (var9 && var25 >= 5.0) {
                  fire(var1, var15, var14, var16, var17, var18, var25, var19, var5);
               }
            }
         }
      }

      return var12;
   }

   @Nullable
   private static ScorchedBiomes.Cells biomes(WorldNoise var0, int[] var1, double[] var2, int var3, int var4) {
      byte[] var5 = new byte[16];
      int[] var6 = new int[16];
      int[] var7 = new int[16];
      boolean var8 = false;

      for (int var9 = 0; var9 < 4; var9++) {
         for (int var10 = 0; var10 < 4; var10++) {
            double var11 = 0.0;
            int var13 = 0;

            for (int var14 = 0; var14 < 4; var14++) {
               for (int var15 = 0; var15 < 4; var15++) {
                  int var16 = (var9 << 2 | var14) << 4 | var10 << 2 | var15;
                  if (var1[var16] != Integer.MIN_VALUE) {
                     var11 += var2[var16];
                     var7[var13++] = var1[var16];
                  }
               }
            }

            if (var13 != 0 && Fragility.possible(var11 / var13, ScorchedBiomes.MEDIAN[0], 0.35)) {
               int var17 = ScorchedBiomes.level(var11 / var13, var0.at(var3 + (var10 << 2) + 2, var4 + (var9 << 2) + 2, 5));
               if (var17 != 0) {
                  Arrays.sort(var7, 0, var13);
                  var5[var9 << 2 | var10] = (byte)var17;
                  var6[var9 << 2 | var10] = var7[var13 / 4] - 8;
                  var8 = true;
               }
            }
         }
      }

      return var8 ? new ScorchedBiomes.Cells(var5, var6) : null;
   }

   static double incidence(int[] var0, int var1, int var2, int var3, int var4, int var5, Vec3 var6) {
      double var7 = slope(var0, var1, var2, var3, 1, 0);
      double var9 = slope(var0, var1, var2, var3, 0, 1);
      double var11 = var6.x - (var4 + 0.5);
      double var13 = var6.y - (var3 + 1);
      double var15 = var6.z - (var5 + 0.5);
      double var17 = Math.sqrt(var11 * var11 + var13 * var13 + var15 * var15);
      if (var17 < 1.0E-6) {
         return 1.0;
      } else {
         var11 /= var17;
         var13 /= var17;
         var15 /= var17;
         double var19 = (-var7 * var11 + var13 - var9 * var15) / Math.sqrt(var7 * var7 + 1.0 + var9 * var9);
         return Math.min(2.5, Math.max(0.0, var19 + 0.1) / Math.max(var13 + 0.1, 0.1));
      }
   }

   static double edge(int var0, int var1, Vec3 var2, double var3) {
      double var5 = Mth.clamp((1.0 - Math.hypot(var0 + 0.5 - var2.x, var1 + 0.5 - var2.z) / var3) / 0.2, 0.0, 1.0);
      return var5 * var5 * (3.0 - 2.0 * var5);
   }

   static double scorchReach(Detonation var0) {
      double var1 = 0.0;
      double var3 = var0.ruinRadius();

      for (int var5 = 0; var5 < 40; var5++) {
         double var6 = (var1 + var3) / 2.0;
         double var8 = var0.fluence(new Vec3(var0.burst().x + var6, var0.groundY() + 1.0, var0.burst().z)) * 2.5;
         if (!Fragility.possible(var8, 6.0, 0.4) && !Fragility.possible(var8, ScorchedBiomes.MEDIAN[0], 0.35)) {
            var3 = var6;
         } else {
            var1 = var6;
         }
      }

      return var1;
   }

   private static double slope(int[] var0, int var1, int var2, int var3, int var4, int var5) {
      double var6 = 0.0;
      int var8 = 0;

      for (int var9 = 1; var9 <= 2; var9++) {
         int var10 = var1 + var4 * var9;
         int var11 = var2 + var5 * var9;
         int var12 = var1 - var4 * var9;
         int var13 = var2 - var5 * var9;
         if (var10 < 16 && var11 < 16 && var0[var11 << 4 | var10] != Integer.MIN_VALUE) {
            var6 += (double)Mth.clamp(var0[var11 << 4 | var10] - var3, -var9, var9) / var9;
            var8++;
         }

         if (var12 >= 0 && var13 >= 0 && var0[var13 << 4 | var12] != Integer.MIN_VALUE) {
            var6 += (double)Mth.clamp(var3 - var0[var13 << 4 | var12], -var9, var9) / var9;
            var8++;
         }
      }

      return var8 == 0 ? 0.0 : var6 / var8;
   }

   private static void rubble(RuinPlanner.Sections var0, int var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      int var8 = Math.min(4, Math.max(1, Math.round(var6 * 0.12F)));
      BlockState[] var9 = var7 * 2 > var6 ? WOOD_RUBBLE : STONE_RUBBLE;

      for (int var10 = 1; var10 <= var8; var10++) {
         int var11 = var2 + var10;
         if (var11 >= var0.maxY || !var0.get(var1, var11, var3).isAir()) {
            break;
         }

         var0.set(var1, var11, var3, var9[(int)(hash(var4, var11, var5, 17) * var9.length)]);
      }
   }

   private static void strip(RuinPlanner.Sections var0, int var1, int var2, int var3, int var4, int var5) {
      Blast.Props var6 = var0.props(var1, var2, var3);
      if (var6.is(1024) || var6.is(2048)) {
         var0.set(var1, var2, var3, hash(var4, var2, var5, 3) < 0.3333333333333333 ? DIRT : COARSE_DIRT);
      }
   }

   private static void fireball(RuinPlanner.Sections var0, int var1, int var2, int var3) {
      if (var0.props(var1, var2, var3).is(4096)) {
         var0.set(var1, var2, var3, ((Block)ModBlocks.TRINITITE.get()).defaultBlockState());
      }

      for (int var4 = 1; var4 <= 3 && var2 + var4 < var0.maxY && var0.props(var1, var2 + var4, var3).is(256); var4++) {
         var0.set(var1, var2 + var4, var3, AIR);
      }
   }

   private static boolean ground(
      RuinPlanner.Sections var0, WorldNoise var1, int var2, int var3, int var4, int var5, int var6, double var7, double var9, boolean var11
   ) {
      Blast.Props var12 = var0.props(var2, var3, var4);
      if (var12.is(16384)) {
         if (struck(var7, 15.0, 0.35, var1, var5, var6, 1, 5)) {
            var0.set(var2, var3, var4, WATER);
         }

         return false;
      } else if (!var12.is(1024) && !var12.is(2048)) {
         return false;
      } else if (var11 && struck(var9, 8.0, 0.25, var1, var5, var6, 3, 3)) {
         strip(var0, var2, var3, var4, var5, var6);
         return true;
      } else {
         if (struck(var7, 15.0, 0.35, var1, var5, var6, 1, 5)) {
            var0.set(var2, var3, var4, struck(var7, 30.0, 0.45, var1, var5, var6, 2, 7) ? PODZOL : (hash(var5, var3, var6, 5) < 0.5 ? COARSE_DIRT : DIRT));
         }

         return false;
      }
   }

   private static void plants(RuinPlanner.Sections var0, WorldNoise var1, int var2, int var3, int var4, int var5, int var6, double var7, boolean var9) {
      int var10 = var3 + 1;
      if (var10 < var0.maxY) {
         Blast.Props var11 = var0.props(var2, var10, var4);
         boolean var12 = var11.is(262144);
         boolean var13 = var11.is(524288);
         if ((var12 || var13)
            && (
               var9
                  || Fragility.possible(var7, 6.0, 0.4)
                     && Fragility.hit(var7, 6.0, 0.4, 0.5 * var1.at(var5 + 0.5, var6 + 0.5, 4) + 0.87 * grain(var5, var10, var6, 41))
            )) {
            if (var13) {
               var0.set(var2, var10, var4, AIR);
            } else {
               for (int var14 = var10 + 1; var14 < var0.maxY && var0.props(var2, var14, var4).is(262144); var14++) {
                  var0.set(var2, var14, var4, AIR);
               }

               Blast.Props var16 = var0.props(var2, var3, var4);
               boolean var15 = !var9 && hash(var5, var10, var6, 43) < 0.08 && (var16.is(8192) || var16.is(4096));
               var0.set(var2, var10, var4, var15 ? DEAD_BUSH_STATE : AIR);
            }
         }
      }
   }

   private static void snowy(RuinPlanner.Sections var0, int var1, int var2, int var3) {
      if (var2 + 1 < var0.maxY && (var0.touched(var1, var2, var3) || var0.touched(var1, var2 + 1, var3))) {
         BlockState var4 = var0.get(var1, var2, var3);
         if (var4.hasProperty(BlockStateProperties.SNOWY)) {
            boolean var5 = var0.props(var1, var2 + 1, var3).is(1048576);
            if ((Boolean)var4.getValue(BlockStateProperties.SNOWY) != var5) {
               for (BlockState var9 : SNOWY_GROUND) {
                  if (var4.getBlock() == var9.getBlock()) {
                     var0.set(var1, var2, var3, (BlockState)var9.setValue(BlockStateProperties.SNOWY, var5));
                  }
               }
            }
         }
      }
   }

   private static void fire(RuinPlanner.Sections var0, int var1, int var2, int var3, int var4, int var5, double var6, double var8, boolean var10) {
      if (var2 + 1 < var0.maxY) {
         double var11 = Math.min(1.0, var6 / 20.0);
         double var13 = var8 >= 2.0 ? 0.5 : 1.0;
         Blast.Props var15 = var0.props(var1, var2, var3);
         if (var0.get(var1, var2 + 1, var3).isAir() && (var15.is(32) || var15.is(8192))) {
            if (var10) {
               var0.fire(var4, var2 + 1, var5, var11, var13);
            } else {
               var0.fire(var4, var2 + 1, var5, var11 * var13, 1.0);
            }
         }
      }
   }

   private static void lay(RuinPlanner.Sections var0, long[] var1, BlockState var2) {
      BlockPos var3 = BlockPos.of(var1[0]);
      Direction var4 = Direction.from3DDataValue((int)var1[2]);
      BlockState var5 = var2.hasProperty(BlockStateProperties.AXIS) ? (BlockState)var2.setValue(BlockStateProperties.AXIS, var4.getAxis()) : var2;

      for (int var6 = 0; var6 < var1[1]; var6++) {
         BlockPos var7 = var3.relative(var4, var6);
         if (var7.getX() >> 4 == var0.chunkX && var7.getZ() >> 4 == var0.chunkZ) {
            int var8 = var7.getX() & 15;
            int var9 = var7.getZ() & 15;
            int var10 = Math.min(var0.maxY - 1, var3.getY() + 8);

            while (var10 > var0.minY && var0.props(var8, var10, var9).is(64)) {
               var10--;
            }

            if (var10 + 1 >= var0.maxY || !var0.props(var8, var10 + 1, var9).is(64)) {
               break;
            }

            var0.set(var8, var10 + 1, var9, var5);
         } else {
            var0.outside.add(var7.asLong());
            var0.outsideState.add(var5);
         }
      }
   }

   static final class Sections {
      final ChunkShot shot;
      final Blast.PropsView view;
      final int minY;
      final int maxY;
      final int sections;
      final int chunkX;
      final int chunkZ;
      private final Int2ObjectOpenHashMap<BlockState> changes = new Int2ObjectOpenHashMap();
      final LongArrayList fires = new LongArrayList();
      final DoubleArrayList fireChance = new DoubleArrayList();
      final DoubleArrayList fireKeep = new DoubleArrayList();
      final LongArrayList outside = new LongArrayList();
      final List<BlockState> outsideState = new ArrayList<>();
      final IntArrayList changed = new IntArrayList();

      Sections(ChunkShot var1, Blast.PropsView var2) {
         this.shot = var1;
         this.view = var2;
         this.minY = var1.minY;
         this.maxY = var1.maxY();
         this.sections = var1.sections;
         this.chunkX = var1.x;
         this.chunkZ = var1.z;
      }

      private int key(int var1, int var2, int var3) {
         return var2 - this.minY >> 4 << 12 | (var2 & 15) << 8 | var3 << 4 | var1;
      }

      BlockState get(int var1, int var2, int var3) {
         if (var2 >= this.minY && var2 < this.maxY) {
            BlockState var4 = (BlockState)this.changes.get(this.key(var1, var2, var3));
            return var4 != null ? var4 : this.shot.raw(var1, var2, var3);
         } else {
            return RuinPlanner.AIR;
         }
      }

      Blast.Props props(int var1, int var2, int var3) {
         return this.view.get(this.get(var1, var2, var3));
      }

      boolean touched(int var1, int var2, int var3) {
         return var2 >= this.minY && var2 < this.maxY && this.changes.containsKey(this.key(var1, var2, var3));
      }

      void set(int var1, int var2, int var3, BlockState var4) {
         if (var2 >= this.minY && var2 < this.maxY) {
            int var5 = this.key(var1, var2, var3);
            this.changes.put(var5, var4);
            this.changed.add(var5);
         }
      }

      void fire(int var1, int var2, int var3, double var4, double var6) {
         if (!(var4 <= 0.0)) {
            this.fires.add(BlockPos.asLong(var1, var2, var3));
            this.fireChance.add(var4);
            this.fireKeep.add(var6);
         }
      }

      private BlockState at(int var1, int var2, int var3) {
         return var1 >> 4 == this.chunkX && var3 >> 4 == this.chunkZ ? this.get(var1 & 15, var2, var3 & 15) : RuinPlanner.AIR;
      }

      @Nullable
      private BlockState fireAt(int var1, int var2, int var3) {
         if (!this.at(var1, var2, var3).isAir()) {
            return null;
         } else {
            Blast.Props var4 = this.view.get(this.at(var1, var2 - 1, var3));
            BlockState var5;
            if (var4.is(32768)) {
               var5 = RuinPlanner.SOUL_FIRE;
            } else if (!var4.is(32) && !var4.is(16)) {
               var5 = RuinPlanner.FIRE;

               for (int var6 = 0; var6 < RuinPlanner.FIRE_FACES.length; var6++) {
                  Direction var7 = RuinPlanner.FIRE_FACE_DIRS[var6];
                  var5 = (BlockState)var5.setValue(
                     RuinPlanner.FIRE_FACES[var6], this.view.get(this.at(var1 + var7.getStepX(), var2 + var7.getStepY(), var3 + var7.getStepZ())).is(32)
                  );
               }
            } else {
               var5 = RuinPlanner.FIRE;
            }

            if (var4.is(16)) {
               return var5;
            } else if (var5.getBlock() != Blocks.FIRE) {
               return null;
            } else {
               for (Direction var9 : RuinPlanner.DIRECTIONS) {
                  if (this.view.get(this.at(var1 + var9.getStepX(), var2 + var9.getStepY(), var3 + var9.getStepZ())).is(32)) {
                     return var5;
                  }
               }

               return null;
            }
         }
      }

      RuinPlan finish(RuinContext var1, long[] var2, @Nullable ScorchedBiomes.Cells var3) {
         int[] var4 = this.changed.toIntArray();
         Arrays.sort(var4);
         int var5 = 0;

         for (int var6 = 0; var6 < var4.length; var6++) {
            if (var6 == 0 || var4[var6] != var4[var6 - 1]) {
               var4[var5++] = var4[var6];
            }
         }

         IntArrayList var34 = new IntArrayList();
         IntArrayList var7 = new IntArrayList();
         ArrayList var8 = new ArrayList();

         for (int var9 = 0; var9 < this.fires.size(); var9++) {
            long var10 = this.fires.getLong(var9);
            int var12 = BlockPos.getX(var10);
            int var13 = BlockPos.getY(var10);
            int var14 = BlockPos.getZ(var10);
            double var15 = RuinPlanner.hash(var12, var13, var14, 29);
            double var17 = this.fireChance.getDouble(var9);
            if (!(var15 >= var17)) {
               int var19 = var13 - this.minY >> 4;
               if (var19 >= 0 && var19 < this.sections) {
                  BlockState var20 = this.fireAt(var12, var13, var14);
                  if (var20 != null) {
                     int var21 = var19 << 12 | (var13 & 15) << 8 | (var14 & 15) << 4 | var12 & 15;
                     var34.add(var21);
                     var8.add(var20);
                     if (var15 >= var17 * this.fireKeep.getDouble(var9)) {
                        var7.add(var21);
                     }
                  }
               }
            }
         }

         ChunkPos var35 = new ChunkPos(this.chunkX, this.chunkZ);
         if (var5 == 0 && var34.isEmpty() && this.outside.isEmpty() && var2.length == 0) {
            return RuinPlan.nothing(var1, var3);
         } else {
            int[] var36 = new int[256];
            Arrays.fill(var36, Integer.MIN_VALUE);

            for (int var11 = 0; var11 < var5; var11++) {
               int var38 = var4[var11];
               int var41 = var38 & 0xFF;
               var36[var41] = Math.max(var36[var41], this.y(var38));
            }

            int[] var37 = new int[256];

            for (int var39 = 0; var39 < 256; var39++) {
               if (var36[var39] != Integer.MIN_VALUE) {
                  int var42 = var39 & 15;
                  int var44 = var39 >> 4;
                  int var46 = Math.max(var36[var39], this.shot.surface[var39]);

                  while (var46 >= this.minY && this.get(var42, var46, var44).isAir()) {
                     var46--;
                  }

                  var37[var39] = var46;
               }
            }

            int[] var40 = this.heights(var36);
            LongArrayList var43 = new LongArrayList();
            Object2IntOpenHashMap<BlockState> var45 = new Object2IntOpenHashMap<>();
            ArrayList<BlockState> var47 = new ArrayList<>();
            BlockState[] var16 = new BlockState[var5];
            long[] var48 = new long[this.sections];
            int var18 = 0;

            for (int var49 = 0; var49 < var5; var49++) {
               int var51 = var4[var49];
               int var54 = var51 >>> 12;
               int var22 = var51 & 15;
               int var23 = var51 >> 4 & 15;
               int var24 = this.y(var51);
               int var25 = var51 & 0xFF;
               BlockState var26 = this.shot.raw(var22, var24, var23);
               BlockState var27 = (BlockState)this.changes.get(var51);
               if (var27 != null && var26 != var27) {
                  int var28 = var45.computeIfAbsent(var27, var1x -> {
                     var47.add((BlockState)var1x);
                     return var47.size() - 1;
                  });
                  if (var28 >= 1024) {
                     throw new IllegalStateException("Ruins of chunk " + var35 + ": more than 1024 states");
                  }

                  Blast.Props var29 = this.view.get(var26);
                  Blast.Props var30 = this.view.get(var27);
                  var48[var54] = RuinPlan.mixNormal(var48[var54], var29.normal());
                  boolean var31 = var24 < var37[var25];
                  boolean var32 = var24 == var36[var25]
                     || var29.emission() > 0
                     || var30.emission() > 0
                     || var31 && (var29.lightBlock() != var30.lightBlock() || var29.is(512) || var30.is(512));
                  boolean var33 = var29.is(128);
                  if (var32 && !var33) {
                     var43.add(BlockPos.asLong((this.chunkX << 4) + var22, var24, (this.chunkZ << 4) + var23));
                  }

                  var16[var18] = var26;
                  var4[var18++] = var51 | var28 << 20 | (var32 ? 1073741824 : 0) | (var33 ? Integer.MIN_VALUE : 0);
               }
            }

            int[] var50 = new int[var34.size()];

            for (int var52 = 0; var52 < var50.length; var52++) {
               BlockState var55 = (BlockState)var8.get(var52);
               int var56 = var45.computeIfAbsent(var55, var1x -> {
                  var47.add((BlockState)var1x);
                  return var47.size() - 1;
               });
               if (var56 >= 1024) {
                  throw new IllegalStateException("Ruins of chunk " + var35 + ": more than 1024 states");
               }

               var50[var52] = var34.getInt(var52) | var56 << 20;
            }

            if (var18 == 0 && var50.length == 0 && this.outside.isEmpty() && var2.length == 0) {
               return RuinPlan.nothing(var1, var3);
            } else {
               RuinPlan var53 = new RuinPlan(
                  Arrays.copyOf(var4, var18),
                  var48,
                  var47.toArray(new BlockState[0]),
                  Arrays.copyOf(var16, var18),
                  var50,
                  var40,
                  var43.toLongArray(),
                  (long[])this.shot.prints.clone(),
                  this.shot.normalPrints(this.view),
                  this.outside.isEmpty() ? null : this.outside,
                  this.outside.isEmpty() ? null : this.outsideState,
                  var1,
                  var2,
                  var3
               );
               if (!var7.isEmpty()) {
                  var53.blown(var7.toIntArray());
               }

               return var53;
            }
         }
      }

      private int[] heights(int[] var1) {
         IntArrayList var2 = new IntArrayList();
         int var3 = this.minY - 1;

         for (int var4 = 0; var4 < 256; var4++) {
            int var5 = var1[var4];
            if (var5 != Integer.MIN_VALUE) {
               int var6 = var4 & 15;
               int var7 = var4 >> 4;

               for (int var8 = 0; var8 < RuinPlan.HEIGHTMAP_TYPES.length; var8++) {
                  int var9 = this.shot.heights[var8 * 256 + var4];
                  int var10 = Math.max(var9, var5 + 1) - 1;

                  while (var10 >= this.minY && !this.props(var6, var10, var7).opaque(var8)) {
                     var10--;
                  }

                  if (var10 + 1 != var9) {
                     triple(var2, var4 << 3 | var8, var9, var10 + 1);
                  }
               }

               int var13 = this.shot.sky != null ? this.shot.sky[var4] : this.oldSky(var6, var7);
               if (var13 <= var5 + 1) {
                  int var14 = var3;
                  BlockState var15 = this.get(var6, var5 + 1, var7);

                  for (int var11 = var5; var11 >= var3; var11--) {
                     BlockState var12 = this.get(var6, var11, var7);
                     if (this.edgeOccluded(var15, var12)) {
                        var14 = var11 + 1;
                        break;
                     }

                     var15 = var12;
                  }

                  if (var14 != var13) {
                     triple(var2, var4 << 3 | RuinPlan.SKY, var13, var14);
                  }
               }
            }
         }

         return var2.toIntArray();
      }

      private int oldSky(int var1, int var2) {
         BlockState var3 = RuinPlanner.AIR;

         for (int var4 = this.maxY - 1; var4 >= this.minY; var4--) {
            BlockState var5 = this.shot.raw(var1, var4, var2);
            if (this.edgeOccluded(var3, var5)) {
               return var4 + 1;
            }

            var3 = var5;
         }

         return this.minY - 1;
      }

      private static void triple(IntArrayList var0, int var1, int var2, int var3) {
         var0.add(var1);
         var0.add(var2);
         var0.add(var3);
      }

      private boolean edgeOccluded(BlockState var1, BlockState var2) {
         Blast.Props var3 = this.view.get(var2);
         return var3.lightBlock() != 0 ? true : Shapes.faceShapeOccludes(this.view.get(var1).occludeDown(), var3.occludeUp());
      }

      private int y(int var1) {
         return this.minY + (var1 >>> 12 << 4) + (var1 >> 8 & 15);
      }
   }
}
