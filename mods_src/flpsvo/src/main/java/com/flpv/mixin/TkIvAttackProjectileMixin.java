package com.flpv.mixin;

import com.flpv.vehicledmg.VehicleTeamGuard;
import java.util.Collection;
import minecrafttransportsimulator.baseclasses.BoundingBoxHitResult;
import minecrafttransportsimulator.baseclasses.Damage;
import minecrafttransportsimulator.entities.components.AEntityF_Multipart;
import minecrafttransportsimulator.entities.instances.EntityBullet;
import minecrafttransportsimulator.entities.instances.EntityBullet.HitType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {AEntityF_Multipart.class},
   remap = false
)
public abstract class TkIvAttackProjectileMixin {
   @Inject(
      method = {"attackProjectile"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$tkProjectile(Damage var1, EntityBullet var2, Collection<BoundingBoxHitResult> var3, CallbackInfoReturnable<HitType> var4) {
      if (VehicleTeamGuard.refuses(this, var1)) {
         var4.setReturnValue(HitType.ARMOR);
      }
   }
}
