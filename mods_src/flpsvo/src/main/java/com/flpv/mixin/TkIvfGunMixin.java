package com.flpv.mixin;

import com.flpv.server.combat.FLPVVehicleTeamFire;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"ivf.forge.launcher.Zu23Entity", "ivf.forge.launcher.TowedGunEntity"},
   remap = false
)
public abstract class TkIvfGunMixin {
   @Inject(
      method = {"m_6469_(Lnet/minecraft/world/damagesource/DamageSource;F)Z", "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$tkHurt(DamageSource var1, float var2, CallbackInfoReturnable<Boolean> var3) {
      if (FLPVVehicleTeamFire.refusesEntityVehicle((Entity)(Object)this, var1)) {
         var3.setReturnValue(false);
      }
   }
}
