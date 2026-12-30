package com.flpv.mixin;

import com.flpv.server.combat.FLPVVehicleTeamFire;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.blocks.components.ABlockBase.Axis;
import minecrafttransportsimulator.entities.instances.EntityBullet;
import minecrafttransportsimulator.entities.instances.PartGun;
import minecrafttransportsimulator.entities.instances.EntityBullet.HitType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {EntityBullet.class},
   remap = false
)
public abstract class TkIvBulletBlastMixin {
   @Inject(
      method = {"performGenericHitLogic"},
      at = {@At("HEAD")},
      require = 0
   )
   private static void flpv$tkBlastStart(PartGun var0, int var1, Point3D var2, Axis var3, HitType var4, CallbackInfo var5) {
      try {
         if (var0 != null && var0.world != null && !var0.world.isClient() && var0.lastController != null) {
            FLPVVehicleTeamFire.enterBlast(var0.lastController.getID());
         }
      } catch (Throwable var7) {
      }
   }

   @Inject(
      method = {"performGenericHitLogic"},
      at = {@At("RETURN")},
      require = 0
   )
   private static void flpv$tkBlastEnd(PartGun var0, int var1, Point3D var2, Axis var3, HitType var4, CallbackInfo var5) {
      FLPVVehicleTeamFire.exitBlast();
   }
}
