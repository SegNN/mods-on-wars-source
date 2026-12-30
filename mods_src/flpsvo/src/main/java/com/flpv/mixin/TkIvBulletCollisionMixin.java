package com.flpv.mixin;

import com.flpv.server.combat.FLPVVehicleTeamFire;
import com.flpv.vehicledmg.VehicleTeamGuard;
import java.util.UUID;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.entities.components.AEntityE_Interactable;
import minecrafttransportsimulator.mcinterface.AWrapperWorld;
import minecrafttransportsimulator.packets.instances.PacketEntityBulletHitCollision;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {PacketEntityBulletHitCollision.class},
   remap = false
)
public abstract class TkIvBulletCollisionMixin {
   @Inject(
      method = {"handle"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$tkCollision(AWrapperWorld var1, AEntityE_Interactable<?> var2, BoundingBox var3, CallbackInfoReturnable<Boolean> var4) {
      UUID var5 = FLPVVehicleTeamFire.packetSender();
      if (var5 != null && VehicleTeamGuard.refuses(var2, var5)) {
         var4.setReturnValue(false);
      }
   }
}
