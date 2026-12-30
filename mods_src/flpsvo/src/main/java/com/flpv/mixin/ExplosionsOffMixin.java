package com.flpv.mixin;

import com.flpv.server.FLPVExplosions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.fullfud.fullfud.core.DroneExplosionEffects"},
   remap = false
)
public abstract class ExplosionsOffMixin {
   @Inject(
      method = {"applyExplosionDamage", "applyDirectImpactVehicleDamage*", "applyFlamingoVehicleDemolition"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void flpv$off(CallbackInfo var0) {
      if (FLPVExplosions.off()) {
         var0.cancel();
      }
   }
}
