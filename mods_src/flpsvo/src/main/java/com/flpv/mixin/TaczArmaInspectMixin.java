package com.flpv.mixin;

import com.flpv.client.view.ArmaGunHands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.tacz.guns.client.gameplay.LocalPlayerInspect"},
   remap = false
)
public class TaczArmaInspectMixin {
   @Inject(
      method = {"inspect"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$armaInspect(CallbackInfo var1) {
      try {
         if (ArmaGunHands.inspect()) {
            var1.cancel();
         }
      } catch (Throwable var3) {
      }
   }
}
