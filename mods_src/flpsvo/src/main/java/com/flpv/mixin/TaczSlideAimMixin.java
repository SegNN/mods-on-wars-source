package com.flpv.mixin;

import com.flpv.client.view.SightHold;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.tacz.guns.client.animation.statemachine.GunAnimationStateContext"},
   remap = false
)
public abstract class TaczSlideAimMixin {
   @Inject(
      method = {"shouldSlide"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$noLeanAtSight(CallbackInfoReturnable<Boolean> var1) {
      if (var1.getReturnValueZ() && SightHold.straight()) {
         var1.setReturnValue(false);
      }
   }
}
