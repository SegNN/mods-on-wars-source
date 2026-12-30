package com.flpv.mixin;

import com.flpv.server.FLPVServerEvents;
import minecrafttransportsimulator.baseclasses.Damage;
import minecrafttransportsimulator.entities.components.AEntityE_Interactable;
import minecrafttransportsimulator.entities.instances.APart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {AEntityE_Interactable.class},
   remap = false
)
public abstract class AEntityE_InteractableMixin {
   @Inject(
      method = {"attack"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onAttackBaseCheck(Damage var1, CallbackInfo var2) {
      AEntityE_Interactable<?> var3 = (AEntityE_Interactable<?>)(Object)this;
      if (var3.world != null && !var3.world.isClient()) {
         double var4 = var3.position.x;
         double var6 = var3.position.z;
         if (var3 instanceof APart var8 && var8.entityOn != null) {
            var4 = var8.entityOn.position.x;
            var6 = var8.entityOn.position.z;
         }

         if (FLPVServerEvents.isInsideAnyBase(var4, var6)) {
            if (var1 != null && var1.entityResponsible != null && FLPVServerEvents.isOperatorId(var1.entityResponsible.getID())) {
               return;
            }

            var2.cancel();
         }
      }
   }
}
