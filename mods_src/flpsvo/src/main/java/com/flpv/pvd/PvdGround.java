package com.flpv.pvd;

import com.flpv.data.FLPVStructures;
import com.flpv.data.StructureCollisionGeometry;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class PvdGround {
   private PvdGround() {
   }

   private static boolean soft(BlockState var0) {
      return var0.isAir()
         || var0.getBlock() instanceof SnowLayerBlock
         || var0.getBlock() instanceof BushBlock
         || var0.canBeReplaced() && var0.getFluidState().isEmpty();
   }

   public static int floor(Level var0, BlockPos var1) {
      return soft(var0.getBlockState(var1)) ? var1.getY() : var1.getY() + 1;
   }

   private static List<BlockPos> cells(FLPVStructures var0, double var1, double var3, double var5, int var7) {
      BlockPos var8 = new BlockPos(Mth.floor(var1), Mth.floor(var3), Mth.floor(var5));
      HashSet var9 = new HashSet();

      for (BlockPos var11 : StructureCollisionGeometry.collisionTemplateFor(var0, var7).relativeBoxes().keySet()) {
         var9.add(var8.offset(var11));
      }

      return new ArrayList<>(var9);
   }

   public static boolean free(Level var0, FLPVStructures var1, double var2, double var4, double var6, int var8) {
      int var9 = Mth.floor(var4);
      int var10 = 0;
      int var11 = 0;
      int var12 = 0;

      for (BlockPos var14 : cells(var1, var2, var4, var6, var8)) {
         BlockState var15 = var0.getBlockState(var14);
         boolean var16 = soft(var15);
         if (var14.getY() != var9) {
            if (!var16) {
               return false;
            }
         } else {
            var10++;
            if (!var16) {
               var11++;
            } else if (soft(var0.getBlockState(var14.below()))) {
               var12++;
            }
         }
      }

      return var10 > 0 && var11 * 5 <= var10 && var12 * 5 <= var10;
   }

   public static void clear(Level var0, FLPVStructures var1, double var2, double var4, double var6, int var8) {
      for (BlockPos var10 : cells(var1, var2, var4, var6, var8)) {
         BlockState var11 = var0.getBlockState(var10);
         if (!var11.isAir() && soft(var11)) {
            var0.setBlock(var10, Blocks.AIR.defaultBlockState(), 18);
         }
      }
   }
}
