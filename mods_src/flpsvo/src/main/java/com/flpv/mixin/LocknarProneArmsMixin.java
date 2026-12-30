package com.flpv.mixin;

import com.tacz.guns.api.item.IGun;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.locknar.taczammocheck.tactical.client.ProneTacticalAnimationClient"},
   remap = false
)
public class LocknarProneArmsMixin {
   private static AbstractClientPlayer flpv$rendered;

   @Inject(
      method = {"applyPoseAfterSetup"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private static void flpv$begin(AbstractClientPlayer var0, PlayerModel<?> var1, CallbackInfo var2) {
      flpv$rendered = var0;
   }

   @Inject(
      method = {"applyPoseAfterSetup"},
      at = {@At("RETURN")},
      remap = false,
      require = 0
   )
   private static void flpv$end(AbstractClientPlayer var0, PlayerModel<?> var1, CallbackInfo var2) {
      flpv$rendered = null;
   }

   @ModifyArg(
      method = {"stationary"},
      at = @At(
         value = "INVOKE",
         target = "Lorg/joml/Quaternionf;rotateX(F)Lorg/joml/Quaternionf;",
         ordinal = 2
      ),
      index = 0,
      remap = false,
      require = 0
   )
   private static float flpv$armsFlat(float var0) {
      AbstractClientPlayer var1 = flpv$rendered;
      return var1 != null && IGun.getIGunOrNull(var1.getMainHandItem()) == null
         ? var0 - Mth.clamp(var1.getXRot(), -70.0F, 70.0F) * (float) (Math.PI / 180.0)
         : var0;
   }
}
