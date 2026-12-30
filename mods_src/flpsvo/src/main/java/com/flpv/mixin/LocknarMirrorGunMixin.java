package com.flpv.mixin;

import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.locknar.taczammocheck.tactical.LocknarDoorKickMod"},
   remap = false
)
public class LocknarMirrorGunMixin {
   @Inject(
      method = {"addCreativeTabItems"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$noMirrorGun(BuildCreativeModeTabContentsEvent var1, CallbackInfo var2) {
      var2.cancel();
   }
}
