package com.flpv.compat;

import com.flpv.FLPV;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

public final class SecurityCraftGuard {
   private static final Set<Long> LOGGED = new HashSet<>();

   private SecurityCraftGuard() {
   }

   public static void orphanedScannerDoor(Level var0, BlockPos var1) {
      synchronized (SecurityCraftGuard.class) {
         if (LOGGED.size() < 256 && LOGGED.add(var1.asLong())) {
            FLPV.LOGGER
               .warn(
                  "[FLPV] SecurityCraft scanner door at {} {} {} has no lower half: the leftover upper half is removed (it crashed the server tick before)",
                  new Object[]{var1.getX(), var1.getY(), var1.getZ()}
               );
         }
      }

      if (var0 != null && !var0.isClientSide && var0.getServer() != null) {
         MinecraftServer var5 = var0.getServer();
         BlockPos var3 = var1.immutable();
         var5.tell(
            new TickTask(
               var5.getTickCount() + 1,
               () -> {
                  BlockState var2 = var0.getBlockState(var3);
                  if (var2.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                     && var2.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER
                     && !var0.getBlockState(var3.below()).hasProperty(DoorBlock.OPEN)) {
                     var0.setBlock(var3, Blocks.AIR.defaultBlockState(), 3);
                  }
               }
            )
         );
      }
   }
}
