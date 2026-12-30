package com.flpv.mixin;

import mcinterface1201.WrapperEntity;
import minecrafttransportsimulator.entities.components.AEntityB_Existing;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {WrapperEntity.class},
   remap = false
)
public abstract class MTSWrapperEntityMixin {
   @Shadow
   @Final
   public Entity entity;

   @Inject(
      method = {"setRiding"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onSetRidingSafe(AEntityB_Existing var1, CallbackInfo var2) {
      if (this.entity == null) {
         var2.cancel();
      } else {
         if (var1 == null) {
            var2.cancel();

            try {
               if (this.entity.isPassenger()) {
                  this.entity.stopRiding();
               }
            } catch (Throwable var4) {
            }
         }
      }
   }
}
