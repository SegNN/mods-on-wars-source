package com.flpv.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.raiiiden.warborn.client.patch.PatchHumanoidRender"},
   remap = false
)
public class WarbornPatchRenderMixin {
   @Inject(
      method = {"renderPatches"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private static void flpv$ownPatches(CallbackInfo var0) {
      var0.cancel();
   }
}
