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
   targets = {"ivf.forge.vehicle.HumveeEntity"},
   remap = false
)
public abstract class TkIvfHumveeMixin {
   @Unique
   private static Object flpv$effectNone;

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
      method = {"damagePart(Livf/humvee/HumveeDamage$Part;DLnet/minecraft/world/damagesource/DamageSource;Livf/forge/vehicle/BallisticDamage$Separation;)Z"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$tkPart(@Coerce Object var1, double var2, DamageSource var4, @Coerce Object var5, CallbackInfoReturnable<Boolean> var6) {
      if (this.flpv$tkRefused(var4)) {
         var6.setReturnValue(false);
      }
   }

   @Inject(
      method = {"bulletPoints(Livf/humvee/HumveeDamage$Part;ILnet/minecraft/world/damagesource/DamageSource;Livf/forge/vehicle/BallisticDamage$Separation;)Livf/humvee/BulletRules$Effect;"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$tkBullet(@Coerce Object var1, int var2, DamageSource var3, @Coerce Object var4, CallbackInfoReturnable<Object> var5) {
      if (this.flpv$tkRefused(var3)) {
         try {
            if (flpv$effectNone == null) {
               Class var6 = Class.forName("ivf.humvee.BulletRules$Effect", false, this.getClass().getClassLoader());
               flpv$effectNone = var6.getField("NONE").get(null);
            }

            var5.setReturnValue(flpv$effectNone);
         } catch (Throwable var7) {
         }
      }
   }

   @Inject(
      method = {"applyWeaponDamage(FLnet/minecraft/world/damagesource/DamageSource;)Z"},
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
