package com.flpv.mixin;

import com.alrex.parcool.common.Parkourability;
import com.alrex.parcool.common.stamina.ReadonlyStamina;
import com.flpv.compat.parcool.FLPVParCoolGuard;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(
   value = {Parkourability.class},
   remap = false
)
public class ParCoolParkourabilityMixin {
   @ModifyVariable(
      method = {"updateStaminaInRemote"},
      at = @At("HEAD"),
      argsOnly = true
   )
   private ReadonlyStamina flpv$serverStamina(ReadonlyStamina var1) {
      return ((Parkourability)(Object)this).player() instanceof ServerPlayer var2 && !var2.level().isClientSide ? FLPVParCoolGuard.clampReport(var2, var1) : var1;
   }
}
