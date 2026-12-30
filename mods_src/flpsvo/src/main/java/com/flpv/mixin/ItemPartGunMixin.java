package com.flpv.mixin;

import minecrafttransportsimulator.entities.instances.EntityPlayerGun;
import minecrafttransportsimulator.items.components.AItemBase;
import minecrafttransportsimulator.items.instances.ItemPartGun;
import minecrafttransportsimulator.mcinterface.AWrapperWorld;
import minecrafttransportsimulator.mcinterface.IWrapperPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {AItemBase.class},
   remap = false
)
public abstract class ItemPartGunMixin {
   @Inject(
      method = {"onUsed"},
      at = {@At("HEAD")}
   )
   private void cleanupStaleEntityPlayerGun(AWrapperWorld var1, IWrapperPlayer var2, CallbackInfoReturnable<Boolean> var3) {
      if (!var1.isClient() && (Object)this instanceof ItemPartGun) {
         try {
            EntityPlayerGun var4 = (EntityPlayerGun)EntityPlayerGun.playerServerGuns.get(var2.getID());
            if (var4 != null && (var4.player == null || !var4.player.isValid())) {
               EntityPlayerGun.playerServerGuns.remove(var2.getID());
            }
         } catch (Throwable var5) {
         }
      }
   }
}
