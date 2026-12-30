package com.flpv.inbound.client.far;

import com.flpv.inbound.client.map.TerrainTiles;
import java.util.OptionalInt;
import java.util.function.IntPredicate;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class FarTerrain {
   private FarTerrain() {
   }

   public static Sightline.Heights of(ClientLevel var0) {
      return (var1, var2) -> {
         LevelChunk var3 = var0.getChunkSource().getChunk(var1 >> 4, var2 >> 4, false);
         if (var3 != null) {
            return var3.getHeight(Types.MOTION_BLOCKING, var1 & 15, var2 & 15) + 1;
         } else {
            OptionalInt var4 = TerrainTiles.height(var1, var2);
            return var4.isPresent() ? var4.getAsInt() : Double.NaN;
         }
      };
   }

   public static Sightline.Heights dust(ClientLevel var0) {
      DustHeightCache var1 = DustHeightCache.forWorld(var0);
      Sightline.Heights var2 = of(var0);
      return (var3, var4) -> {
         LevelChunk var5 = var0.getChunkSource().getChunk(var3 >> 4, var4 >> 4, false);
         return var1.at(
            var3, var4, var0.getGameTime(), var5 == null ? 20 : 1, (var2xx, var3x) -> var5 == null ? var2.at(var2xx, var3x) : dustY(var5, var2xx, var3x) + 1
         );
      };
   }

   static int dustY(LevelChunk var0, int var1, int var2) {
      int var3 = var0.getHeight(Types.MOTION_BLOCKING, var1 & 15, var2 & 15);
      MutableBlockPos var4 = new MutableBlockPos(var1, var3, var2);
      return belowCanopy(var3, var0.getMinBuildHeight(), var0.getBlockState(var4).is(BlockTags.LEAVES), var2x -> {
         BlockState var3x = var0.getBlockState(var4.setY(var2x));
         return !Types.MOTION_BLOCKING_NO_LEAVES.isOpaque().test(var3x);
      });
   }

   static int belowCanopy(int var0, int var1, boolean var2, IntPredicate var3) {
      if (!var2) {
         return var0;
      } else {
         int var4 = var0;

         while (var4 > var1 && var3.test(var4)) {
            var4--;
         }

         return var4;
      }
   }

   public static FarTerrain.Water water(ClientLevel var0) {
      MutableBlockPos var1 = new MutableBlockPos();
      return (var2, var3) -> {
         LevelChunk var4 = var0.getChunkSource().getChunk(var2 >> 4, var3 >> 4, false);
         if (var4 != null) {
            int var6 = var4.getHeight(Types.MOTION_BLOCKING, var2 & 15, var3 & 15) - 1;
            if (var6 < var4.getMinBuildHeight()) {
               return Double.NaN;
            } else {
               return var4.getFluidState(var1.set(var2, var6, var3)).is(FluidTags.WATER) ? 1.0 : 0.0;
            }
         } else {
            OptionalInt var5 = TerrainTiles.waterDepth(var2, var3);
            return var5.isPresent() ? (var5.getAsInt() > 0 ? 1 : 0) : Double.NaN;
         }
      };
   }

   @FunctionalInterface
   public interface Water {
      double at(int var1, int var2);
   }
}
