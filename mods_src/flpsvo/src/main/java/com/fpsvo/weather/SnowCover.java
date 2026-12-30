package com.fpsvo.weather;

import com.flpv.data.StructureCollisionWorld;
import com.flpv.ivf.IvfFleet;
import com.fpsvo.SvoConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;

public final class SnowCover {
   private static final int BATCH = 8;
   private static final int QUIET = 18;
   private static float carry;

   private SnowCover() {
   }

   static void tick(ServerLevel var0, float var1) {
      SvoConfig.Data var2 = SvoConfig.C;
      if (var2.accumulate && !(var1 < 0.05F) && !var0.players().isEmpty()) {
         RandomSource var3 = var0.random;
         int var4 = var2.maxChangesPerTick;
         int var5 = var2.radiusChunks;

         for (ServerPlayer var7 : var0.players()) {
            float var8 = var2.columnsPerTick * var1 / 8.0F + carry;
            int var9 = (int)var8;
            carry = var8 - var9;
            ChunkPos var10 = var7.chunkPosition();

            for (int var11 = 0; var11 < var9; var11++) {
               LevelChunk var12 = var0.getChunkSource()
                  .getChunkNow(var10.x + var3.nextInt(2 * var5 + 1) - var5, var10.z + var3.nextInt(2 * var5 + 1) - var5);
               if (var12 != null) {
                  for (int var13 = 0; var13 < 8; var13++) {
                     int var14 = var12.getPos().getMinBlockX() + var3.nextInt(16);
                     int var15 = var12.getPos().getMinBlockZ() + var3.nextInt(16);
                     if (column(var0, var12, var14, var15, var1)) {
                        if (--var4 <= 0) {
                           return;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static int grow(ServerLevel var0, BlockPos var1, int var2, int var3, float var4) {
      int var5 = 0;
      ChunkPos var6 = new ChunkPos(var1);
      RandomSource var7 = var0.random;

      for (int var8 = 0; var8 < var3; var8++) {
         for (int var9 = -var2; var9 <= var2; var9++) {
            for (int var10 = -var2; var10 <= var2; var10++) {
               LevelChunk var11 = var0.getChunkSource().getChunkNow(var6.x + var9, var6.z + var10);
               if (var11 != null) {
                  for (int var12 = 0; var12 < 24; var12++) {
                     if (column(var0, var11, var11.getPos().getMinBlockX() + var7.nextInt(16), var11.getPos().getMinBlockZ() + var7.nextInt(16), var4)) {
                        var5++;
                     }
                  }
               }
            }
         }
      }

      return var5;
   }

   public static int clear(ServerLevel var0, BlockPos var1, int var2) {
      int var3 = 0;
      MutableBlockPos var4 = new MutableBlockPos();

      for (int var5 = var1.getX() - var2; var5 <= var1.getX() + var2; var5++) {
         for (int var6 = var1.getZ() - var2; var6 <= var1.getZ() + var2; var6++) {
            LevelChunk var7 = var0.getChunkSource().getChunkNow(var5 >> 4, var6 >> 4);
            if (var7 != null) {
               var4.set(var5, var7.getHeight(Types.MOTION_BLOCKING, var5 & 15, var6 & 15) + 1, var6);
               if (var7.getBlockState(var4).is(Blocks.SNOW)) {
                  var0.setBlock(var4, Blocks.AIR.defaultBlockState(), 3);
                  var3++;
               }
            }
         }
      }

      return var3;
   }

   static boolean column(ServerLevel var0, LevelChunk var1, int var2, int var3, float var4) {
      int var5 = var1.getHeight(Types.MOTION_BLOCKING, var2 & 15, var3 & 15);
      BlockPos var6 = new BlockPos(var2, var5 + 1, var3);
      if (var0.isInWorldBounds(var6) && var0.getBrightness(LightLayer.BLOCK, var6) < 10) {
         BlockState var7 = var1.getBlockState(var6);
         if (StructureCollisionWorld.roofOver(var0, var2, var3, var6.getY()) == Integer.MIN_VALUE) {
            BlockState var8 = Blocks.SNOW.defaultBlockState();
            if (var7.isAir() && SvoConfig.C.freezeWater && freeze(var0, var1, var6.below())) {
               return true;
            } else if (var1.getBlockState(var6.below()).is(Blocks.MOSS_BLOCK)) {
               var0.setBlock(var6.below(), Blocks.SNOW_BLOCK.defaultBlockState(), 18);
               return true;
            } else if (var7.is(Blocks.SNOW)) {
               int var10 = (Integer)var7.getValue(SnowLayerBlock.LAYERS);
               if (var10 >= depth(var0, var1, var6, var5, var4)) {
                  return false;
               } else {
                  var0.setBlock(var6, (BlockState)var7.setValue(SnowLayerBlock.LAYERS, var10 + 1), 18);
                  return true;
               }
            } else if (var7.isAir()) {
               if (!var8.canSurvive(var0, var6)) {
                  return false;
               } else {
                  var0.setBlock(var6, var8, 18);
                  cap(var0, var1, var6.below(), true);
                  return true;
               }
            } else if (SvoConfig.C.buryPlants && buriable(var7)) {
               if (var7.getBlock() instanceof DoublePlantBlock && var7.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER) {
                  BlockPos var9 = var6.above();
                  if (var0.getBlockState(var9).is(var7.getBlock())) {
                     var0.setBlock(var9, Blocks.AIR.defaultBlockState(), 50);
                  }
               }

               var0.setBlock(var6, Blocks.AIR.defaultBlockState(), 50);
               if (var8.canSurvive(var0, var6)) {
                  var0.setBlock(var6, var8, 18);
                  cap(var0, var1, var6.below(), true);
               }

               return true;
            } else {
               return false;
            }
         } else if (!var7.is(Blocks.SNOW)) {
            return false;
         } else {
            var0.setBlock(var6, Blocks.AIR.defaultBlockState(), 18);
            cap(var0, var1, var6.below(), false);
            return true;
         }
      } else {
         return false;
      }
   }

   private static void cap(ServerLevel var0, LevelChunk var1, BlockPos var2, boolean var3) {
      BlockState var4 = var1.getBlockState(var2);
      if (var4.hasProperty(BlockStateProperties.SNOWY) && (Boolean)var4.getValue(BlockStateProperties.SNOWY) != var3) {
         var0.setBlock(var2, (BlockState)var4.setValue(BlockStateProperties.SNOWY, var3), 18);
      }
   }

   private static boolean freeze(ServerLevel var0, LevelChunk var1, BlockPos var2) {
      BlockState var3 = var1.getBlockState(var2);
      if (var3.getBlock() instanceof LiquidBlock && var3.getFluidState().is(FluidTags.WATER)) {
         boolean var4 = false;

         for (Direction var6 : Plane.HORIZONTAL) {
            BlockPos var7 = var2.relative(var6);
            LevelChunk var8 = var7.getX() >> 4 == var1.getPos().x && var7.getZ() >> 4 == var1.getPos().z
               ? var1
               : var0.getChunkSource().getChunkNow(var7.getX() >> 4, var7.getZ() >> 4);
            if (var8 == null) {
               return false;
            }

            if (!(var8.getBlockState(var7).getBlock() instanceof LiquidBlock)) {
               var4 = true;
               break;
            }
         }

         if (!var4 && var0.random.nextInt(4) != 0) {
            return false;
         } else if (!var0.getEntities((Entity)null, new AABB(var2).inflate(2.0), IvfFleet::isIvfVehicle).isEmpty()) {
            return false;
         } else {
            var0.setBlock(var2, Blocks.ICE.defaultBlockState(), 3);
            return true;
         }
      } else {
         return false;
      }
   }

   static boolean buriable(BlockState var0) {
      return var0.is(Blocks.GRASS)
         || var0.is(Blocks.FERN)
         || var0.is(Blocks.DEAD_BUSH)
         || var0.is(Blocks.TALL_GRASS)
         || var0.is(Blocks.LARGE_FERN)
         || var0.is(Blocks.MOSS_CARPET)
         || var0.is(BlockTags.SMALL_FLOWERS)
         || var0.is(BlockTags.TALL_FLOWERS);
   }

   static int depth(ServerLevel var0, LevelChunk var1, BlockPos var2, int var3, float var4) {
      if (var0.getBlockState(var2.below()).is(BlockTags.LEAVES)) {
         return 1;
      } else {
         int var5 = var2.getX();
         int var6 = var2.getZ();
         int var7 = 0;
         int var8 = 0;
         int[] var9 = new int[]{
            height(var0, var1, var5 + 1, var6, var3),
            height(var0, var1, var5 - 1, var6, var3),
            height(var0, var1, var5, var6 + 1, var3),
            height(var0, var1, var5, var6 - 1, var3)
         };

         for (int var13 : var9) {
            if (var13 > var3) {
               var7++;
            } else if (var13 < var3) {
               var8++;
            }
         }

         float var14 = 1.0F + var4 * 3.0F + noise(var5, var6) * 1.3F + Math.min(2, var7) * 1.1F - (var8 == 4 ? 1.2F : 0.0F);
         return Mth.clamp(Math.round(var14), 1, SvoConfig.C.maxLayers);
      }
   }

   private static int height(ServerLevel var0, LevelChunk var1, int var2, int var3, int var4) {
      LevelChunk var5 = var2 >> 4 == var1.getPos().x && var3 >> 4 == var1.getPos().z ? var1 : var0.getChunkSource().getChunkNow(var2 >> 4, var3 >> 4);
      return var5 == null ? var4 : var5.getHeight(Types.MOTION_BLOCKING, var2 & 15, var3 & 15);
   }

   static float noise(int var0, int var1) {
      float var2 = var0 / 20.0F;
      float var3 = var1 / 20.0F;
      int var4 = Mth.floor(var2);
      int var5 = Mth.floor(var3);
      float var6 = var2 - var4;
      float var7 = var3 - var5;
      var6 = var6 * var6 * (3.0F - 2.0F * var6);
      var7 = var7 * var7 * (3.0F - 2.0F * var7);
      float var8 = hash(var4, var5);
      float var9 = hash(var4 + 1, var5);
      float var10 = hash(var4, var5 + 1);
      float var11 = hash(var4 + 1, var5 + 1);
      return Mth.lerp(var7, Mth.lerp(var6, var8, var9), Mth.lerp(var6, var10, var11));
   }

   private static float hash(int var0, int var1) {
      int var2 = var0 * 374761393 + var1 * 668265263;
      var2 = (var2 ^ var2 >>> 13) * 1274126177;
      return ((var2 ^ var2 >>> 16) & 65535) / 32767.5F - 1.0F;
   }
}
