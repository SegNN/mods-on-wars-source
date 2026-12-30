package com.flpv.inbound.grid.block;

import com.flpv.inbound.compat.SubLevels;
import com.flpv.inbound.grid.BlackoutWorld;
import com.flpv.inbound.grid.ChunkLights;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public interface Unlit {
   Block lit();

   static MutableComponent name(Supplier<Block> var0) {
      return Component.translatable("block.flpv.unlit", new Object[]{((Block)var0.get()).getName()});
   }

   static void placed(BlockState var0, Level var1, BlockPos var2, BlockState var3) {
      if (var1 instanceof ServerLevel var4 && !var3.is(var0.getBlock()) && BlackoutWorld.powered(var4, var2)) {
         BlackoutWorld.get(var4).relightLater(var2);
      }
   }

   static void neighborChanged(BlockState var0, Level var1, BlockPos var2) {
      if (var1 instanceof ServerLevel var3 && SubLevels.isInPlot(var3, Vec3.atCenterOf(var2))) {
         ChunkLights.relight(var3, var2, var0);
      }
   }

   static void randomTick(BlockState var0, ServerLevel var1, BlockPos var2) {
      if (BlackoutWorld.powered(var1, var2)) {
         BlackoutWorld.get(var1).relightLater(var2);
      }
   }

   static ItemStack clone(Supplier<Block> var0) {
      return new ItemStack((ItemLike)var0.get());
   }
}
