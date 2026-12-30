package com.flpv.mixin;

import com.flpv.compat.FLPVFpvEase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.fullfud.fullfud.common.entity.FpvDroneDamage"},
   remap = false
)
public abstract class ShadedWarFpvDamageMixin {
   @ModifyVariable(
      method = {"shot"},
      at = @At("HEAD"),
      argsOnly = true,
      require = 0
   )
   private static float flpv$harder(float var0) {
      return var0 * 12.0F;
   }

   @Inject(
      method = {"layout"},
      at = {@At("RETURN")},
      cancellable = true,
      require = 0
   )
   private static void flpv$wider(@Coerce Object var0, CallbackInfoReturnable<Object> var1) {
      var1.setReturnValue(FLPVFpvEase.widen(var1.getReturnValue()));
   }
}
