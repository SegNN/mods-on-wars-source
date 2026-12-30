package com.flpv.mixin;

import com.flpv.client.view.ArmaGunHands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(
   targets = {"com.tacz.guns.client.renderer.item.GunItemRendererWrapper"},
   remap = false
)
public abstract class TaczCameraSteadyMixin {
   @ModifyArg(
      method = {"lambda$applyLevelCameraAnimation$2"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/tacz/guns/client/renderer/item/GunItemRendererWrapper;applyLevelCameraAnimation(Lnet/minecraftforge/client/event/ViewportEvent$ComputeCameraAngles;Lnet/minecraft/world/item/ItemStack;F)V"
      ),
      index = 2,
      remap = false,
      require = 0
   )
   private float flpv$steadyLevel(float var1) {
      return var1 * ArmaGunHands.cameraLeft();
   }

   @ModifyArg(
      method = {"lambda$applyItemInHandCameraAnimation$3"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/tacz/guns/util/math/MathUtil;multiplyQuaternion(Lorg/joml/Quaternionf;F)Lorg/joml/Quaternionf;"
      ),
      index = 1,
      remap = false,
      require = 0
   )
   private static float flpv$steadyHand(float var0) {
      return var0 * ArmaGunHands.cameraLeft();
   }
}
