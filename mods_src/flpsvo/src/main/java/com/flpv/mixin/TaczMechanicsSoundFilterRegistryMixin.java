package com.flpv.mixin;

import net.minecraft.client.resources.sounds.SoundInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"ru.liko.tacz_mechanics.client.sound.SoundFilterRegistry"},
   remap = false
)
public class TaczMechanicsSoundFilterRegistryMixin {
   @Inject(
      method = {"register"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$disableRegister(SoundInstance var0, float var1, CallbackInfo var2) {
      var2.cancel();
   }

   @Inject(
      method = {"tick"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$disableTick(CallbackInfo var0) {
      var0.cancel();
   }
}
