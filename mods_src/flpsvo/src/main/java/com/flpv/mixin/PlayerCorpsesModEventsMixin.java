package com.flpv.mixin;

import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.playercorpses.event.ModEvents$ForgeEvents"},
   remap = false
)
public class PlayerCorpsesModEventsMixin {
   @Inject(
      method = {"onPlayerDeath"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void onPlayerDeath(LivingDeathEvent var0, CallbackInfo var1) {
      var1.cancel();
   }
}
