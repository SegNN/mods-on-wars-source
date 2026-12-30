package com.flpv.mixin;

import com.flpv.vehicledmg.VehicleDamageGate;
import com.flpv.vehicledmg.VehicleDamageHooks;
import minecrafttransportsimulator.baseclasses.Damage;
import minecrafttransportsimulator.entities.instances.PartEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {PartEngine.class},
   remap = false
)
public abstract class VdmgEngineAttackMixin {
   @Inject(
      method = {"attack"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$vdmgGate(Damage var1, CallbackInfo var2) {
      if (VehicleDamageGate.attack(this, var1, false)) {
         var2.cancel();
      }
   }

   @Inject(
      method = {"update"},
      at = {@At("TAIL")},
      require = 0
   )
   private void flpv$vdmgPower(CallbackInfo var1) {
      VehicleDamageHooks.limitEngine((PartEngine)(Object)this);
   }
}
