package com.flpv.mixin;

import com.flpv.compat.MtsProjectileCompat;
import com.flpv.vehicledmg.VehicleBlastPolicy;
import minecrafttransportsimulator.baseclasses.Damage;
import minecrafttransportsimulator.baseclasses.Explosion;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.mcinterface.AWrapperWorld;
import minecrafttransportsimulator.mcinterface.IWrapperEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {Explosion.class},
   remap = false
)
public class MTSExplosionMixin {
   @Shadow
   @Final
   private AWrapperWorld world;
   @Shadow
   @Final
   private Point3D position;

   @Redirect(
      method = {"doEntityDamage"},
      at = @At(
         value = "INVOKE",
         target = "Lminecrafttransportsimulator/mcinterface/IWrapperEntity;attack(Lminecrafttransportsimulator/baseclasses/Damage;)V"
      )
   )
   private void absorbRiderDamageWhileVehicleLives(IWrapperEntity var1, Damage var2) {
      if (!MtsProjectileCompat.isRidingLiveMtsVehicle(var1)) {
         var1.attack(var2);
      }
   }

   @Inject(
      method = {"doBlockDamage"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$noTerrainDamageAtVehicles(CallbackInfo var1) {
      try {
         if (this.world != null && this.position != null && VehicleBlastPolicy.keepTerrainAt(this.world, this.position)) {
            var1.cancel();
         }
      } catch (Throwable var3) {
      }
   }
}
