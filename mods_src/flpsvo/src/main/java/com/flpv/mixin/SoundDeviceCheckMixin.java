package com.flpv.mixin;

import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({SoundEngine.class})
public abstract class SoundDeviceCheckMixin {
   @Unique
   private long flpv$nextDeviceCheck = System.nanoTime();

   @Inject(
      method = {"shouldChangeDevice", "m_194512_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$seldom(CallbackInfoReturnable<Boolean> var1) {
      long var2 = System.nanoTime();
      if (var2 - this.flpv$nextDeviceCheck < 0L) {
         var1.setReturnValue(false);
      } else {
         this.flpv$nextDeviceCheck = var2 + 3000000000L;
      }
   }
}
