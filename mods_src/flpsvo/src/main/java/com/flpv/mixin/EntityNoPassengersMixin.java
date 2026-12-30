package com.flpv.mixin;

import java.util.List;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {Entity.class},
   priority = 900
)
public abstract class EntityNoPassengersMixin {
   @Inject(
      method = {"getIndirectPassengers", "m_146897_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$nobodyRides(CallbackInfoReturnable<Iterable<Entity>> var1) {
      if (!((Entity)(Object)this).isVehicle()) {
         var1.setReturnValue(List.of());
      }
   }
}
