package com.flpv.mixin;

import com.flpv.client.view.SightHold;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"mirsario.cameraoverhaul.CameraSystem"},
   remap = false
)
public abstract class CameraOverhaulFlyMixin {
   @Inject(
      method = {"onCameraUpdate(Lmirsario/cameraoverhaul/CameraContext;D)V"},
      at = {@At("HEAD")},
      require = 0,
      remap = false
   )
   private void flpv$noLeanInVehicles(@Coerce Object var1, double var2, CallbackInfo var4) {
      try {
         SightHold.vehicleStands(var1);
      } catch (Throwable var6) {
      }
   }

   @Inject(
      method = {"modifyCameraTransform(Lmirsario/cameraoverhaul/utilities/Transform;)V"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0,
      remap = false
   )
   private void flpv$noShakeWhileFlying(@Coerce Object var1, CallbackInfo var2) {
      try {
         LocalPlayer var3 = Minecraft.getInstance().player;
         if (var3 != null && var3.getAbilities().flying) {
            var2.cancel();
         } else {
            SightHold.cameraBefore(var1);
         }
      } catch (Throwable var4) {
      }
   }

   @Inject(
      method = {"modifyCameraTransform(Lmirsario/cameraoverhaul/utilities/Transform;)V"},
      at = {@At("RETURN")},
      require = 0,
      remap = false
   )
   private void flpv$steadyAtSight(@Coerce Object var1, CallbackInfo var2) {
      try {
         SightHold.cameraAfter(var1);
      } catch (Throwable var4) {
      }
   }
}
