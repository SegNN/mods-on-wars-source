package com.flpv.inbound.warhead;

import com.flpv.inbound.util.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

public final class SurfaceBlocks {
   private SurfaceBlocks() {
   }

   static boolean backed(ServerLevel var0, BlockPos var1, Direction var2) {
      BlockPos var3 = var1.relative(var2.getOpposite());
      return !Terrain.ready(var0, var3) ? true : solid(var0, var3, var0.getBlockState(var3));
   }

   public static boolean solid(ServerLevel var0, BlockPos var1, BlockState var2) {
      return var2.getFluidState().isEmpty() && var2.isFaceSturdy(var0, var1, Direction.UP) && var2.isFaceSturdy(var0, var1, Direction.DOWN);
   }

   public static int supportedTop(ServerLevel var0, int var1, int var2, int var3, int var4) {
      MutableBlockPos var5 = new MutableBlockPos(var1, var3, var2);
      int var6 = Math.min(var3, var4);

      while (var6 < var4 && solid(var0, var5.setY(var6), var0.getBlockState(var5))) {
         var6++;
      }

      return var6;
   }

   public static int excavationTop(ServerLevel var0, int var1, int var2, int var3, int var4, double var5) {
      int var7 = (int)Math.floor(var5 + 1.0E-5);
      int var8 = supportedTop(var0, var1, var2, var3, Math.min(var4, var7));
      BlockPos var9 = BlockPos.containing(var1, var5 - 1.0E-5, var2);
      return var9.getY() >= var8 && var9.getY() < var4 && solid(var0, var9, var0.getBlockState(var9)) ? var9.getY() + 1 : var8;
   }

   public static boolean cohesive(BlockState var0) {
      return SlabBreach.material(var0) != BreachModel.Material.EARTH;
   }
}
