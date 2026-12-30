package com.flpv.mixin;

import com.flpv.housing.FLPVHousing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({FlowingFluid.class})
public abstract class FlowingFluidMixin {
   @Inject(
      method = {"canSpreadTo", "m_75977_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$plotBorder(
      BlockGetter var1,
      BlockPos var2,
      BlockState var3,
      Direction var4,
      BlockPos var5,
      BlockState var6,
      FluidState var7,
      Fluid var8,
      CallbackInfoReturnable<Boolean> var9
   ) {
      if (var1 instanceof ServerLevel var10 && FLPVHousing.fluidStops(var10, var2, var5)) {
         var9.setReturnValue(false);
      }
   }
}
