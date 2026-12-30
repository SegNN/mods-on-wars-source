package com.flpv.mixin;

import com.flpv.compat.FLPVDroneFire;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.fullfud.fullfud.common.entity.FpvDroneImpact"},
   remap = false
)
public abstract class ShadedWarFireMixin {
   @Inject(
      method = {"fireLauncher"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void flpv$p1sun(@Coerce Object var0, ServerPlayer var1, CallbackInfo var2) {
      if (FLPVDroneFire.detonate(var0, var1)) {
         var2.cancel();
      }
   }
}
