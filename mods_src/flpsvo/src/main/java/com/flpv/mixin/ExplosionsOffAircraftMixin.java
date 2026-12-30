package com.flpv.mixin;

import com.flpv.server.FLPVExplosions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"ivf.forge.aircraft.Su25Entity", "ivf.forge.aircraft.mi8.Mi8Entity", "ivf.forge.aircraft.ah1z.Ah1zEntity", "ivf.forge.aircraft.f16.F16Entity"},
   remap = false
)
public abstract class ExplosionsOffAircraftMixin {
   @Inject(
      method = {"blast"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$off(CallbackInfo var1) {
      if (FLPVExplosions.off()) {
         var1.cancel();
      }
   }
}
