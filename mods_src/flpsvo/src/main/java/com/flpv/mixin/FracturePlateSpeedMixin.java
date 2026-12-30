package com.flpv.mixin;

import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.raiiiden.warborn.common.event.PlateSpeedHandler"},
   remap = false
)
public abstract class FracturePlateSpeedMixin {
   @Inject(
      method = {"onPlayerTick"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$onceASecond(PlayerTickEvent var0, CallbackInfo var1) {
      if (var0.player != null && (var0.player.tickCount + var0.player.getId()) % 20 != 0) {
         var1.cancel();
      }
   }
}
