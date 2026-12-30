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
   targets = {"com.tacz.guns.client.event.FirstPersonRenderGunEvent"},
   remap = false
)
public abstract class TaczSmoothAimMixin {
   @Redirect(
      method = {"applyFirstPersonGunTransform"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/tacz/guns/util/math/SecondOrderDynamics;update(F)F",
         ordinal = 1
      ),
      remap = false,
      require = 0
   )
   private static float flpv$smoothAim(SecondOrderDynamics var0, float var1) {
      float var2 = var0.update(var1);
      float var3 = FpGunMotion.aim(var1);
      return FpView.smoothAim() ? var3 : var2;
   }
}
