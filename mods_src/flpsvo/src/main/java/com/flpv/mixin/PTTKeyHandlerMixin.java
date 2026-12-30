package com.flpv.mixin;

import com.flpv.client.FLPVKeyMappings;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"de.maxhenkel.voicechat.voice.client.PTTKeyHandler"},
   remap = false
)
public abstract class PTTKeyHandlerMixin {
   @Inject(
      method = {"isPTTDown()Z"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   @Dynamic("Enables Simple Voice Chat microphone recording when FrontPole tactical squad (B) or commander (X) radio is pressed.")
   private void flpv$isPttDownForTacticalRadio(CallbackInfoReturnable<Boolean> var1) {
      if (FLPVKeyMappings.isAnyRadioDown()) {
         var1.setReturnValue(true);
      }
   }

   @Inject(
      method = {"isAnyDown()Z"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   @Dynamic("Ensures isAnyDown reports active state when radio is pressed.")
   private void flpv$isAnyDownForTacticalRadio(CallbackInfoReturnable<Boolean> var1) {
      if (FLPVKeyMappings.isAnyRadioDown()) {
         var1.setReturnValue(true);
      }
   }
}
