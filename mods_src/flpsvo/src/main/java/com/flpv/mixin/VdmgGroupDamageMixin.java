package com.flpv.mixin;

import com.flpv.vehicledmg.VehicleDamageGate;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.entities.components.AEntityE_Interactable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {AEntityE_Interactable.class},
   remap = false
)
public abstract class VdmgGroupDamageMixin {
   @Inject(
      method = {"damageCollisionBox"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$vdmgGroup(BoundingBox var1, double var2, CallbackInfo var4) {
      if (VehicleDamageGate.groupDamage(this, var1, var2)) {
         var4.cancel();
      }
   }
}
