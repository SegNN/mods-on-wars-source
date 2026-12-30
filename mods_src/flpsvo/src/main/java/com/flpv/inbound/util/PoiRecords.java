package com.flpv.inbound.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.state.BlockState;

public final class PoiRecords {
   private PoiRecords() {
   }

   public static void recordIfMissing(ServerLevel var0, BlockPos var1, BlockState var2) {
      PoiTypes.forState(var2).ifPresent(var2x -> {
         if (var0.getPoiManager().getType(var1).isEmpty()) {
            var0.getPoiManager().add(var1, var2x);
         }
      });
   }

   public static void recordWithNeighbours(ServerLevel var0, BlockPos var1, BlockState var2) {
      recordIfMissing(var0, var1, var2);
      MutableBlockPos var3 = new MutableBlockPos();

      for (Direction var7 : Direction.values()) {
         var3.setWithOffset(var1, var7);
         if (Terrain.ready(var0, var3)) {
            BlockState var8 = var0.getBlockState(var3);
            if (PoiTypes.hasPoi(var8)) {
               recordIfMissing(var0, var3.immutable(), var8);
            }
         }
      }
   }
}
