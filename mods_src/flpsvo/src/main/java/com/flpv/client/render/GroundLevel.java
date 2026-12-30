package com.flpv.client.render;

import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class GroundLevel {
   private static final int UP = 3;
   private static final int DOWN = 5;
   private static final int SIDE = 3;
   private static final float STEP = 0.55F;

   private GroundLevel() {
   }

   public static float at(Level var0, MutableBlockPos var1, double var2, double var4, int var6, float var7) {
      int var8 = Mth.floor(var2);
      int var9 = Mth.floor(var4);
      float var10 = column(var0, var1, var8, var9, var6, var7);
      float var11 = Math.min(
         middle(column(var0, var1, var8 - 3, var9, var6, var7), var10, column(var0, var1, var8 + 3, var9, var6, var7)),
         middle(column(var0, var1, var8, var9 - 3, var6, var7), var10, column(var0, var1, var8, var9 + 3, var6, var7))
      );
      return var10 - var11 > 0.55F ? var11 : var10;
   }

   private static float column(Level var0, MutableBlockPos var1, int var2, int var3, int var4, float var5) {
      if (!var0.hasChunkAt(var1.set(var2, var4, var3))) {
         return var5;
      } else {
         float var6 = top(var0, var1);
         if (var6 > 0.0F) {
            for (int var10 = var4; var10 <= var4 + 3; var10++) {
               float var8 = top(var0, var1.set(var2, var10 + 1, var3));
               if (var8 <= 0.0F) {
                  return var10 + var6;
               }

               var6 = var8;
            }

            return var5;
         } else {
            for (int var7 = var4 - 1; var7 >= var4 - 5; var7--) {
               var6 = top(var0, var1.set(var2, var7, var3));
               if (var6 > 0.0F) {
                  return var7 + var6;
               }
            }

            return var5;
         }
      }
   }

   private static float top(Level var0, BlockPos var1) {
      BlockState var2 = var0.getBlockState(var1);
      if (var2.isAir()) {
         return 0.0F;
      } else if (var2.getBlock() instanceof SnowLayerBlock) {
         return ((Integer)var2.getValue(SnowLayerBlock.LAYERS)).intValue() / 8.0F;
      } else {
         VoxelShape var3 = var2.getCollisionShape(var0, var1);
         return var3.isEmpty() ? 0.0F : (float)var3.max(Axis.Y);
      }
   }

   private static float middle(float var0, float var1, float var2) {
      return Math.max(Math.min(var0, var1), Math.min(Math.max(var0, var1), var2));
   }
}
