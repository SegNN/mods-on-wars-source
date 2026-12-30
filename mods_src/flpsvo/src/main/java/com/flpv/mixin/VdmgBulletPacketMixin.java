package com.flpv.mixin;

import com.flpv.vehicledmg.VehicleDamageHooks;
import java.util.UUID;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.entities.components.AEntityE_Interactable;
import minecrafttransportsimulator.mcinterface.AWrapperWorld;
import minecrafttransportsimulator.packets.instances.PacketEntityBulletHitEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {PacketEntityBulletHitEntity.class},
   remap = false
)
public abstract class VdmgBulletPacketMixin {
   @Shadow
   @Final
   @Mutable
   private double amount;
   @Shadow
   @Final
   private UUID gunID;

   @Inject(
      method = {"handle"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$vdmgCheck(AWrapperWorld var1, AEntityE_Interactable<?> var2, BoundingBox var3, CallbackInfoReturnable<Boolean> var4) {
      double var5 = VehicleDamageHooks.checkBulletReport(var1, this.gunID, this.amount, var2);
      if (var5 < 0.0) {
         var4.setReturnValue(false);
      } else {
         this.amount = var5;
      }
   }
}
