package com.flpv.mixin;

import com.flpv.client.view.FpGunMotion;
import com.flpv.client.view.FpView;
import com.tacz.guns.util.math.SecondOrderDynamics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(
   targets = {"com.tacz.guns.client.event.CameraSetupEvent"},
   remap = false
)
public abstract class TaczSmoothFovMixin {
   @Redirect(
      method = {"applyScopeMagnification", "applyGunModelFovModifying"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/tacz/guns/util/math/SecondOrderDynamics;update(F)F"
      ),
      remap = false,
      require = 0
   )
   private static float flpv$smoothFov(SecondOrderDynamics var0, float var1) {
      float var2 = var0.update(var1);
      return FpView.smoothAim() ? FpGunMotion.follow(var0, var1) : var2;
   }
}
