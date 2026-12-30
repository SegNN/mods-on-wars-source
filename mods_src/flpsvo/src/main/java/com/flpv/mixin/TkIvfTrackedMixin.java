package com.flpv.mixin;

import com.flpv.server.combat.FLPVVehicleTeamFire;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"ivf.forge.vehicle.Bmp2Entity"},
   remap = false
)
public abstract class TkIvfTrackedMixin {
   @Unique
   private boolean flpv$tkRefused(DamageSource var1) {
      return FLPVVehicleTeamFire.refusesEntityVehicle((Entity)(Object)this, var1);
   }

   @Inject(
      method = {"m_6469_(Lnet/minecraft/world/damagesource/DamageSource;F)Z", "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$tkHurt(DamageSource var1, float var2, CallbackInfoReturnable<Boolean> var3) {
      if (this.flpv$tkRefused(var1)) {
         var3.setReturnValue(false);
      }
   }

   @Inject(
      method = {"applyHullDamage(FLnet/minecraft/world/damagesource/DamageSource;)Z"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$tkHull(float var1, DamageSource var2, CallbackInfoReturnable<Boolean> var3) {
      if (this.flpv$tkRefused(var2)) {
         var3.setReturnValue(false);
      }
   }

   @Inject(
      method = {"damageModule(Livf/forge/vehicle/TrackedBallistics$Module;DLnet/minecraft/world/damagesource/DamageSource;)V"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$tkModule(@Coerce Object var1, double var2, DamageSource var4, CallbackInfo var5) {
      if (this.flpv$tkRefused(var4)) {
         var5.cancel();
      }
   }

   @Inject(
      method = {"startCookOff(Lnet/minecraft/world/damagesource/DamageSource;)V"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$tkCookOff(DamageSource var1, CallbackInfo var2) {
      if (this.flpv$tkRefused(var1)) {
         var2.cancel();
      }
   }
}
