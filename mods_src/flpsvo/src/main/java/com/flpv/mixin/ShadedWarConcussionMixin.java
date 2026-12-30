package com.flpv.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.fullfud.fullfud.client.vfx.ConcussionScreen"},
   remap = false
)
public abstract class ShadedWarConcussionMixin {
   @Inject(
      method = {"drawBlur"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void flpv$noBlurWithPack(CallbackInfo var0) {
      var0.cancel();
   }

   @Inject(
      method = {"drawTunnel"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void flpv$noTunnel(CallbackInfo var0) {
      var0.cancel();
   }
}
