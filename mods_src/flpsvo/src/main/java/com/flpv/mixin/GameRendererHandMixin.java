package com.flpv.mixin;

import com.flpv.client.atmo.FLPVAtmosphere;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({GameRenderer.class})
public abstract class GameRendererHandMixin {
   @Inject(
      method = {"renderItemInHand", "m_109120_"},
      at = {@At("TAIL")},
      remap = false,
      require = 0
   )
   private void flpv$afterHand(PoseStack var1, Camera var2, float var3, CallbackInfo var4) {
      try {
         FLPVAtmosphere.afterHand(var3);
      } catch (Throwable var6) {
      }
   }
}
