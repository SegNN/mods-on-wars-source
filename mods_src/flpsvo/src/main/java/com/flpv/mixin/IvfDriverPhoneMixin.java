package com.flpv.mixin;

import com.flpv.client.c4.FLPVPhoneClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"ivf.forge.client.DriverPoseClient"},
   remap = false
)
public abstract class IvfDriverPhoneMixin {
   @Inject(
      method = {"seatedHands()Z"},
      at = {@At("RETURN")},
      cancellable = true,
      require = 0
   )
   private static void flpv$phoneInHand(CallbackInfoReturnable<Boolean> var0) {
      try {
         if (var0.getReturnValueZ() && FLPVPhoneClient.holdsPhone(FLPVPhoneClient.rendering())) {
            var0.setReturnValue(false);
         }
      } catch (Throwable var2) {
      }
   }

   @Inject(
      method = {"ownDriver()Z"},
      at = {@At("RETURN")},
      cancellable = true,
      require = 0
   )
   private static void flpv$ownPhoneHand(CallbackInfoReturnable<Boolean> var0) {
      try {
         if (var0.getReturnValueZ() && FLPVPhoneClient.holdsPhone(Minecraft.getInstance().player)) {
            var0.setReturnValue(false);
         }
      } catch (Throwable var2) {
      }
   }
}
