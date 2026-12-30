package com.flpv.mixin;

import net.minecraft.client.resources.sounds.SoundInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"ru.liko.tacz_mechanics.client.sound.SoundFilterUtil"},
   remap = false
)
public class TaczMechanicsSoundFilterMixin {
   @Inject(
      method = {"applyLowPassFilter"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$disableLowPassFilter(SoundInstance var0, float var1, CallbackInfoReturnable<Boolean> var2) {
      var2.setReturnValue(false);
   }
}
