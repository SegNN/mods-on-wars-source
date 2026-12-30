package com.flpv.mixin;

import com.flpv.client.view.ScopeLens;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.tacz.guns.client.renderer.scope.ScopeLensContour"},
   remap = false
)
public abstract class TaczLensRimMixin {
   @Inject(
      method = {"prepare"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$ellipse(CallbackInfoReturnable<Object> var0) {
      if (!ScopeLens.exactRim) {
         var0.setReturnValue(null);
      }
   }
}
