package com.flpv.inbound.grid;

import com.flpv.inbound.nuclear.world.NuclearTickets;
import com.flpv.inbound.util.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

final class Substations {
   private Substations() {
   }

   static void sync(ServerLevel var0, PowerGrid var1, long var2) {
      for (Node var5 : var1.nodes()) {
         if (var5.block()) {
            BlockPos var6 = var5.pos();
            if (Terrain.ready(var0, var6) && NuclearTickets.aroundLoaded(var0, var6)) {
               BlockState var7 = var0.getBlockState(var6);
               if (var7.getBlock() instanceof SubstationBlock) {
                  boolean var8 = var1.downOutage(var5.id(), var2).isEmpty();
                  if ((Boolean)var7.getValue(SubstationBlock.POWERED) != var8) {
                     var0.setBlock(var6, (BlockState)var7.setValue(SubstationBlock.POWERED, var8), 18);
                  }
               }
            }
         }
      }
   }
}
