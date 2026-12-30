package com.flpv.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   targets = {"com.tacz.guns.compat.playeranimator.PlayerAnimatorCompat"},
   remap = false
)
public abstract class TaczPlayerAnimatorMixin {
   @Inject(
      method = {"isInstalled"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$plainGunPose(CallbackInfoReturnable<Boolean> var0) {
      if (!Boolean.getBoolean("flpv.taczPlayerAnimator")) {
         var0.setReturnValue(false);
      }
   }
}
