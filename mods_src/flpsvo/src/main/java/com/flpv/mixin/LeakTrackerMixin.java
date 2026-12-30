package com.flpv.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"dev.uncandango.alltheleaks.events.common.GameBusEvent"},
   remap = false
)
public abstract class LeakTrackerMixin {
   @Inject(
      method = {"onUnloadChunk"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$notTheChunks(CallbackInfo var0) {
      var0.cancel();
   }
}
