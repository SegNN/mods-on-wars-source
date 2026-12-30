package com.flpv.mixin;

import com.flpv.client.view.FpView;
import net.minecraftforge.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.tacz.guns.client.event.CameraSetupEvent"},
   remap = false
)
public abstract class TaczRecoilFeelMixin {
   @Shadow(
      remap = false
   )
   private static long shootTimeStamp;
   @Unique
   private static Boolean flpv$additions;

   @ModifyArg(
      method = {"initialCameraRecoil"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/tacz/guns/resource/pojo/data/gun/GunRecoil;genPitchSplineFunction(F)Lorg/apache/commons/math3/analysis/polynomials/PolynomialSplineFunction;"
      ),
      remap = false,
      require = 0
   )
   private static float flpv$pitch(float var0) {
      return var0 * FpView.recoil();
   }

   @ModifyArg(
      method = {"initialCameraRecoil"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/tacz/guns/resource/pojo/data/gun/GunRecoil;genYawSplineFunction(F)Lorg/apache/commons/math3/analysis/polynomials/PolynomialSplineFunction;"
      ),
      remap = false,
      require = 0
   )
   private static float flpv$yaw(float var0) {
      return var0 * FpView.recoilYaw();
   }

   @Inject(
      method = {"initialCameraRecoil"},
      at = {@At("RETURN")},
      remap = false,
      require = 0
   )
   private static void flpv$wallClock(CallbackInfo var0) {
      if (flpv$additions == null) {
         flpv$additions = ModList.get().isLoaded("taczadditions");
      }

      if (flpv$additions && shootTimeStamp >= 0L && shootTimeStamp < 1000000000000L) {
         shootTimeStamp = System.currentTimeMillis();
      }
   }
}
