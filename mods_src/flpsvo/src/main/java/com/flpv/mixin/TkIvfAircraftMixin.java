package com.flpv.mixin;

import com.flpv.server.combat.FLPVVehicleTeamFire;
import net.minecraft.util.RandomSource;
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
   targets = {"ivf.forge.aircraft.Su25Entity", "ivf.forge.aircraft.mi8.Mi8Entity", "ivf.forge.aircraft.ah1z.Ah1zEntity", "ivf.forge.aircraft.f16.F16Entity"},
   remap = false
)
public abstract class TkIvfAircraftMixin {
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
      method = {"blast"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$tkBlast(@Coerce Object var1, double var2, double var4, DamageSource var6, CallbackInfo var7) {
      if (this.flpv$tkRefused(var6)) {
         var7.cancel();
      }
   }

   @Inject(
      method = {"round"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$tkRound(@Coerce Object var1, @Coerce Object var2, @Coerce Object var3, float var4, DamageSource var5, CallbackInfo var6) {
      if (this.flpv$tkRefused(var5)) {
         var6.cancel();
      }
   }

   @Inject(
      method = {"tailpipeBurst"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void flpv$tkBurst(@Coerce Object var1, RandomSource var2, DamageSource var3, CallbackInfo var4) {
      if (this.flpv$tkRefused(var3)) {
         var4.cancel();
      }
   }
}
