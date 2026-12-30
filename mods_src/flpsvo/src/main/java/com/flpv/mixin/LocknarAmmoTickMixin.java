package com.flpv.mixin;

import java.util.Map;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.locknar.taczammocheck.AmmoCheckServer"},
   remap = false
)
public class LocknarAmmoTickMixin {
   @Shadow(
      remap = false
   )
   @Final
   private static Map<?, ?> SESSIONS;

   @Inject(
      method = {"tick"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$onceASecond(PlayerTickEvent var0, CallbackInfo var1) {
      if ((var0.player.tickCount + var0.player.getId()) % 20 != 0 && !SESSIONS.containsKey(var0.player.getUUID())) {
         var1.cancel();
      }
   }
}
