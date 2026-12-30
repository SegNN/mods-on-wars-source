package com.flpv.mixin;

import com.flpv.vehicledmg.VehicleDamageGate;
import minecrafttransportsimulator.baseclasses.Damage;
import minecrafttransportsimulator.entities.instances.PartGroundDevice;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {PartGroundDevice.class},
   remap = false
)
public abstract class VdmgWheelAttackMixin {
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
}
