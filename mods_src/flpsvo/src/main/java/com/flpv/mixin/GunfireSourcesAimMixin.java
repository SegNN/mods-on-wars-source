package com.flpv.mixin;

import com.flpv.client.FLPVGunfireDefaults;
import com.tacz.guns.api.event.common.GunFireEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.senko.gunfirelight.source.GunfireSources"},
   remap = false
)
public class GunfireSourcesAimMixin {
   @Inject(
      method = {"onGunFire"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$noOwnFlashWhileAiming(GunFireEvent var0, CallbackInfo var1) {
      if (FLPVGunfireDefaults.ownShotWhileAiming(var0.getShooter())) {
         var1.cancel();
      }
   }
}
