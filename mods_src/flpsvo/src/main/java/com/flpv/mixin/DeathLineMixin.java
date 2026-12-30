package com.flpv.mixin;

import com.flpv.server.combat.FLPVDeathCause;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.CombatTracker;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({CombatTracker.class})
public class DeathLineMixin {
   @Shadow(
      aliases = {"f_19277_"},
      remap = false
   )
   @Final
   private LivingEntity mob;

   @Inject(
      method = {"getDeathMessage", "m_19293_"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$munitionAlone(CallbackInfoReturnable<Component> var1) {
      var1.setReturnValue(FLPVDeathCause.line(this.mob, (Component)var1.getReturnValue()));
   }
}
