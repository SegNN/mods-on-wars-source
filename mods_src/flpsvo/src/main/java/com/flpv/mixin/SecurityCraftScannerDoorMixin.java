package com.flpv.mixin;

import com.flpv.compat.SecurityCraftGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"net.geforcemods.securitycraft.blockentities.ScannerDoorBlockEntity"},
   remap = false
)
public abstract class SecurityCraftScannerDoorMixin {
   @Inject(
      method = {"onEntityViewed(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/phys/BlockHitResult;)Z"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$orphanedHalf(LivingEntity var1, BlockHitResult var2, CallbackInfoReturnable<Boolean> var3) {
      BlockEntity var4 = (BlockEntity)(Object)this;
      Level var5 = var4.getLevel();
      if (var5 != null) {
         BlockPos var6 = var4.getBlockPos();
         BlockState var7 = var5.getBlockState(var6);
         if (var7.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && var7.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) {
            if (!var5.getBlockState(var6.below()).hasProperty(DoorBlock.OPEN)) {
               SecurityCraftGuard.orphanedScannerDoor(var5, var6);
               var3.setReturnValue(false);
            }
         }
      }
   }
}
