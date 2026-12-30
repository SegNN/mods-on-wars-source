package com.flpv.mixin;

import com.flpv.vehicledmg.VehicleDamageHooks;
import minecrafttransportsimulator.entities.instances.PartGun;
import minecrafttransportsimulator.mcinterface.IWrapperItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {PartGun.class},
   remap = false
)
public abstract class VdmgGunReloadMixin {
   @Inject(
      method = {"tryToReload"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$vdmgJam(IWrapperItemStack var1, boolean var2, CallbackInfoReturnable<Boolean> var3) {
      if (VehicleDamageHooks.gunJammed((PartGun)(Object)this)) {
         var3.setReturnValue(false);
      }
   }
}
