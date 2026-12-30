package com.flpv.mixin;

import com.flpv.client.FLPVVoxyLens;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.raiiiden.taczso.PipScope"},
   remap = false
)
public class TaczsoVoxyLensMixin {
   @Inject(
      method = {"mode()Lcom/raiiiden/taczso/PipScopeMode;"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$voxyLens(CallbackInfoReturnable<Object> var0) {
      Object var1 = FLPVVoxyLens.override(var0.getReturnValue());
      if (var1 != null) {
         var0.setReturnValue(var1);
      }
   }
}
