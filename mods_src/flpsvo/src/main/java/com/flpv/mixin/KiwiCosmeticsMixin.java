package com.flpv.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"snownee.kiwi.contributor.ContributorsClient"},
   remap = false
)
public abstract class KiwiCosmeticsMixin {
   @Inject(
      method = {"addLayers", "onKeyInput"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$noHats(CallbackInfo var0) {
      var0.cancel();
   }
}
