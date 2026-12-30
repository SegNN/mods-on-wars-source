package com.flpv.mixin.inbound.mwc;

import com.flpv.inbound.compat.VehicleCombat;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"ivf.forge.vehicle.VehicleWorld"},
   remap = false
)
public abstract class IvfBlastWakeMixin {
   @Inject(
      method = {"dormant"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void inbound$keepBlastVehicleActive(Entity var1, CallbackInfoReturnable<Boolean> var2) {
      if (VehicleCombat.airborneFromBlast(var1)) {
         var2.setReturnValue(false);
      }
   }
}
