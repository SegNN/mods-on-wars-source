package com.flpv.lumber;

import com.flpv.block.FLPVBlocks;
import com.flpv.block.LongMachineBlock;
import com.flpv.block.SawBlock;
import com.flpv.block.entity.SawBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class FLPVSaws {
   private FLPVSaws() {
   }

   static SawBlock block() {
      return (SawBlock)FLPVBlocks.SAWMILL_SAW.get();
   }

   static BlockPos posOf(FLPVLumber.Site var0) {
      return new BlockPos(var0.saw[0], var0.saw[1], var0.saw[2]);
   }

   static BlockState at(ServerLevel var0, FLPVLumber.Site var1) {
      return var1 != null && var1.saw != null ? block().at(var0, posOf(var1)) : null;
   }

   static BlockPos point(Level var0, BlockPos var1) {
      BlockState var2 = var0.getBlockState(var1);
      return var2.getBlock() instanceof SawBlock ? LongMachineBlock.middle(var2, var1) : var1;
   }

   static void show(ServerLevel var0, FLPVLumber.Site var1, FLPVLumber.SawJob var2) {
      BlockState var3 = at(var0, var1);
      if (var3 != null) {
         BlockPos var4 = posOf(var1);
         boolean var5 = var2 != null && var2.ticks < var2.total;
         if (var0.getBlockEntity(var4) instanceof SawBlockEntity var6) {
            var6.show(var1.sawQueue, var5 ? var2.total : 0, var5 ? var0.getGameTime() - var2.ticks : 0L);
         }

         int var8 = (Integer)var3.getValue(LongMachineBlock.WORK);
         if (var5 ? var8 != 1 : var8 == 1) {
            LongMachineBlock.work(var0, var4, var5 ? 1 : 2);
         }
      }
   }

   static double[] out(ServerLevel var0, FLPVLumber.Site var1) {
      BlockState var2 = at(var0, var1);
      if (var2 == null) {
         return null;
      } else {
         Direction var3 = (Direction)var2.getValue(LongMachineBlock.FACING);
         Direction var4 = var3.getClockWise().getOpposite();
         BlockPos var5 = posOf(var1);
         boolean var6 = true;

         for (int var7 = 2; var7 <= 3; var7++) {
            var6 &= var0.getBlockState(var5.relative(var4, var7)).getCollisionShape(var0, var5.relative(var4, var7)).isEmpty();
         }

         Vec3 var8 = Vec3.atBottomCenterOf(var5)
            .add(var6 ? var4.getStepX() * 2.6 : var3.getStepX() * 1.3, 0.05, var6 ? var4.getStepZ() * 2.6 : var3.getStepZ() * 1.3);
         return new double[]{var8.x, var8.y, var8.z, var4.getAxis() == Axis.X ? 0.0 : 90.0};
      }
   }
}
