package com.flpv.mixin;

import com.flpv.client.FLPVGunfireDefaults;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.senko.gunfirelight.render.HandLighting"},
   remap = false
)
public class GunfireHandLightAimMixin {
   @Inject(
      method = {"collect"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$noHandLightWhileAiming(CallbackInfoReturnable<Integer> var0) {
      if (FLPVGunfireDefaults.aiming()) {
         var0.setReturnValue(0);
      }
   }
}
