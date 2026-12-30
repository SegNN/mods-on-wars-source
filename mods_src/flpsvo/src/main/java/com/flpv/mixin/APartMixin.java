package com.flpv.mixin;

import minecrafttransportsimulator.entities.components.AEntityF_Multipart;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityPlayerGun;
import minecrafttransportsimulator.items.instances.ItemPartGun;
import minecrafttransportsimulator.jsondefs.JSONPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {APart.class},
   remap = false
)
public abstract class APartMixin {
   @Shadow
   public AEntityF_Multipart<?> entityOn;

   @Inject(
      method = {"disableRendering"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onDisableRendering(CallbackInfoReturnable<Boolean> var1) {
      if (this.entityOn instanceof EntityPlayerGun var2) {
         if (var2.player == null || !var2.player.isValid() || var2.player.isSpectator()) {
            var1.setReturnValue(true);
            return;
         }

         if (!(var2.player.getHeldItem() instanceof ItemPartGun var4) || !((JSONPart)var4.definition).gun.handHeld) {
            var1.setReturnValue(true);
            return;
         }

         APart var5 = (APart)(Object)this;
         if (var5.definition != null
            && var4.definition != null
            && ((JSONPart)var5.definition).systemName != null
            && ((JSONPart)var4.definition).systemName != null
            && !((JSONPart)var5.definition).systemName.equalsIgnoreCase(((JSONPart)var4.definition).systemName)) {
            var1.setReturnValue(true);
         }
      }
   }
}
