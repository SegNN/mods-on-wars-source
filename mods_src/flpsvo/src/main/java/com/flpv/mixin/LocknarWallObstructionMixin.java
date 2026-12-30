package com.flpv.mixin;

import com.flpv.client.hud.DownedScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.locknar.taczammocheck.tactical.client.TaczWallObstructionClient"},
   remap = false
)
public class LocknarWallObstructionMixin {
   @Inject(
      method = {"computeObstructedNow"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$noWallForTheDowned(CallbackInfoReturnable<Boolean> var0) {
      if (DownedScreen.down()) {
         var0.setReturnValue(false);
      }
   }

   @Inject(
      method = {"repairAttackKeyAfterObstruction"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$leaveTheButton(boolean var0, CallbackInfo var1) {
      if (DownedScreen.down()) {
         var1.cancel();
      }
   }
}
