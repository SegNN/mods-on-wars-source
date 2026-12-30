package com.fullfud.fullfud.mixin.client;

import com.fullfud.fullfud.client.vfx.VfxRenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({RenderTarget.class})
public abstract class RenderTargetLifecycleMixin {
   @Inject(
      method = {"createBuffers"},
      at = {@At("TAIL")},
      require = 1
   )
   private void fullfud$invalidateSceneCapture(int width, int height, boolean clearError, CallbackInfo ci) {
      VfxRenderPipeline.invalidateSceneCapture((RenderTarget)(Object)this);
   }
}
