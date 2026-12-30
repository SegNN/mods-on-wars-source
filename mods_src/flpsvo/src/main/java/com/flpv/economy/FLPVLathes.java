package com.flpv.economy;

import com.flpv.block.FLPVBlocks;
import com.flpv.block.LatheBlock;
import com.flpv.data.FLPVTeam;
import com.flpv.data.Zone;
import com.flpv.industry.FLPVIndustry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

public final class FLPVLathes {
   private FLPVLathes() {
   }

   static BlockPos posOf(FLPVFactoryPlant.Machine var0) {
      return BlockPos.containing(var0.x, var0.y + 0.01, var0.z);
   }

   static BlockState at(ServerLevel var0, BlockPos var1) {
      return ((LatheBlock)FLPVBlocks.FACTORY_LATHE.get()).at(var0, var1);
   }

   static Direction side(ServerLevel var0, BlockPos var1, Direction var2) {
      return ((LatheBlock)FLPVBlocks.FACTORY_LATHE.get()).side(var0, var1, var2);
   }

   static void put(ServerLevel var0, BlockPos var1, Direction var2) {
      Zone var3 = FLPVFactoryPlant.zoneAt(var0.dimension().location().toString(), var1.getX() + 0.5, var1.getY() + 0.5, var1.getZ() + 0.5);
      ((LatheBlock)FLPVBlocks.FACTORY_LATHE.get()).put(var0, var1, var2, var3 != null && FLPVIndustry.sideOf(var3) == FLPVTeam.BLUE);
   }

   static boolean clear(ServerLevel var0, BlockPos var1) {
      return ((LatheBlock)FLPVBlocks.FACTORY_LATHE.get()).clear(var0, var1);
   }

   static Direction turn(ServerLevel var0, BlockPos var1) {
      return ((LatheBlock)FLPVBlocks.FACTORY_LATHE.get()).turn(var0, var1);
   }

   static void sync(MinecraftServer var0, Iterable<FLPVFactoryPlant.Machine> var1) {
      String var2 = null;
      ServerLevel var3 = null;

      for (FLPVFactoryPlant.Machine var5 : var1) {
         if (!var5.dim.equals(var2)) {
            var2 = var5.dim;
            var3 = FLPVFactoryPlant.levelOf(var0, var2);
         }

         BlockPos var6 = posOf(var5);
         BlockState var7 = at(var3, var6);
         if (var7 != null) {
            int var8 = (Integer)var7.getValue(LatheBlock.WORK);
            if (var5.state == 1 ? var8 != 1 : var8 == 1) {
               LatheBlock.work(var3, var6, var5.state == 1 ? 1 : 2);
            }
         }
      }
   }

   static String name(Direction var0) {
      return LatheBlock.name(var0);
   }
}
