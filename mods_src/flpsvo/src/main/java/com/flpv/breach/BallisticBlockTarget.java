package com.flpv.breach;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

record BallisticBlockTarget(BlockPos damagePos, BlockState damageState, BlockPos hitPos, BlockState hitState) {
   static BallisticBlockTarget fromHit(Level var0, BlockPos var1, BlockState var2) {
      BlockPos var3 = var1;
      BlockState var4 = var2;
      if (var2.getBlock() instanceof DoorBlock && var2.hasProperty(DoorBlock.HALF) && var2.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER) {
         BlockPos var5 = var1.below();
         BlockState var6 = var0.getBlockState(var5);
         if (var6.getBlock() == var2.getBlock()) {
            var3 = var5;
            var4 = var6;
         }
      }

      return new BallisticBlockTarget(var3.immutable(), var4, var1.immutable(), var2);
   }
}
