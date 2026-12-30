package com.flpv.mixin;

import mcinterface1201.BuilderEntityExisting;
import minecrafttransportsimulator.entities.components.AEntityB_Existing;
import minecrafttransportsimulator.entities.instances.EntityPlayerGun;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {BuilderEntityExisting.class},
   remap = false
)
public abstract class IvGunBuilderTickMixin {
   @Shadow
   protected AEntityB_Existing entity;

   @Inject(
      method = {"baseTick", "m_6075_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$seldom(CallbackInfo var1) {
      if (this.entity instanceof EntityPlayerGun var2) {
         BuilderEntityExisting var10 = (BuilderEntityExisting)(Object)this;
         if (var2.activeGun == null && var2.isValid && var10.tickCount % 20 != 0 && !var10.level().isClientSide && var10.playersRequestingData.isEmpty()) {
            double var4 = var2.position.x - var10.getX();
            double var6 = var2.position.y - var10.getY();
            double var8 = var2.position.z - var10.getZ();
            if (var4 * var4 + var6 * var6 + var8 * var8 < 1.0) {
               var1.cancel();
            }
         }
      }
   }
}
