package com.flpv.inbound.nuclear.world;

import com.flpv.housing.FLPVHousing;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.util.PoiRecords;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Clearable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class ColumnScar {
   private static final int FLAGS = 50;

   private ColumnScar() {
   }

   public static void replace(ServerLevel var0, BlockPos var1, BlockState var2, BlockState var3) {
      replace(var0, var1, var2, var3, 50);
   }

   public static void replace(ServerLevel var0, BlockPos var1, BlockState var2, BlockState var3, int var4) {
      if (!FLPVHousing.blastKeeps(var0, var1)) {
         if (var2.hasBlockEntity()) {
            BlockEntity var5 = var0.getBlockEntity(var1);
            if (var5 instanceof RandomizableContainerBlockEntity var6) {
               var6.setLootTable((ResourceLocation)null, 0L);
            }

            Clearable.tryClear(var5);
            var0.getChunkAt(var1).pendingBlockEntities.remove(var1);
         }

         if (!var2.is(var3.getBlock())) {
            PoiRecords.recordIfMissing(var0, var1, var2);
         }

         var0.setBlock(var1, var3, var4);
      }
   }

   static double lit(Level var0, Detonation var1, BlockPos var2) {
      Vec3 var3 = Vec3.atCenterOf(var2).add(0.0, 0.5, 0.0);
      return ThermalShadow.visible(var0, var1.burst(), var3) ? var1.fluence(var3) : 0.0;
   }

   public static final class Budget {
      final boolean ignites;
      int fires;
      final Long2IntOpenHashMap layer = new Long2IntOpenHashMap();

      public Budget(boolean var1) {
         this.ignites = var1;
      }

      public int firesForTest() {
         return this.fires;
      }

      public int layerForTest(ChunkPos var1) {
         return this.layer.get(var1.toLong());
      }
   }
}
