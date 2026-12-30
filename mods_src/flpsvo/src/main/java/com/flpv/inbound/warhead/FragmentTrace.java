package com.flpv.inbound.warhead;

import com.flpv.inbound.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class FragmentTrace {
   private FragmentTrace() {
   }

   public static double trace(Level var0, Vec3 var1, Vec3 var2, double var3, FragmentTrace.Visitor var5) {
      int var6 = floor(var1.x);
      int var7 = floor(var1.y);
      int var8 = floor(var1.z);
      int var9 = (int)Math.signum(var2.x);
      int var10 = (int)Math.signum(var2.y);
      int var11 = (int)Math.signum(var2.z);
      double var12 = var9 == 0 ? Double.MAX_VALUE : Math.abs(1.0 / var2.x);
      double var14 = var10 == 0 ? Double.MAX_VALUE : Math.abs(1.0 / var2.y);
      double var16 = var11 == 0 ? Double.MAX_VALUE : Math.abs(1.0 / var2.z);
      double var18 = var9 == 0 ? Double.MAX_VALUE : (var9 > 0 ? var6 + 1 - var1.x : var1.x - var6) * var12;
      double var20 = var10 == 0 ? Double.MAX_VALUE : (var10 > 0 ? var7 + 1 - var1.y : var1.y - var7) * var14;
      double var22 = var11 == 0 ? Double.MAX_VALUE : (var11 > 0 ? var8 + 1 - var1.z : var1.z - var8) * var16;
      int var24 = var0.getMinBuildHeight();
      int var25 = var0.getMaxBuildHeight();
      int var26 = Integer.MIN_VALUE;
      int var27 = Integer.MIN_VALUE;
      LevelChunk var28 = null;
      MutableBlockPos var29 = new MutableBlockPos();
      Direction var30 = Direction.UP;
      double var31 = 0.0;

      while (true) {
         if (var18 <= var20 && var18 <= var22) {
            var31 = var18;
            var6 += var9;
            var18 += var12;
            var30 = var9 > 0 ? Direction.WEST : Direction.EAST;
         } else if (var20 <= var22) {
            var31 = var20;
            var7 += var10;
            var20 += var14;
            var30 = var10 > 0 ? Direction.DOWN : Direction.UP;
         } else {
            var31 = var22;
            var8 += var11;
            var22 += var16;
            var30 = var11 > 0 ? Direction.NORTH : Direction.SOUTH;
         }

         if (!(var31 >= var3) && var7 >= var24 && var7 < var25) {
            if (var6 >> 4 != var26 || var8 >> 4 != var27) {
               var26 = var6 >> 4;
               var27 = var8 >> 4;
               var28 = chunkNow(var0, var26, var27);
            }

            if (var28 == null) {
               return -1.0;
            }

            var29.set(var6, var7, var8);
            BlockState var33 = var28.getBlockState(var29);
            if (var33.isAir()) {
               continue;
            }

            if (var33.is(ModTags.SHATTERS)) {
               var5.glass(var29.immutable(), var33, var31);
               continue;
            }

            if (var33.getFluidState().isEmpty() && var33.getCollisionShape(var28, var29).isEmpty()) {
               continue;
            }

            var5.stop(var29.immutable(), var33, var31, var1.add(var2.scale(var31)), var30);
            return var31;
         }

         return var3;
      }
   }

   @Nullable
   static LevelChunk chunkNow(Level var0, int var1, int var2) {
      return var0 instanceof ServerLevel var3 ? var3.getChunkSource().getChunkNow(var1, var2) : var0.getChunkSource().getChunk(var1, var2, false);
   }

   private static int floor(double var0) {
      return (int)Math.floor(var0);
   }

   public interface Visitor {
      default void glass(BlockPos var1, BlockState var2, double var3) {
      }

      void stop(BlockPos var1, BlockState var2, double var3, Vec3 var5, Direction var6);
   }
}
