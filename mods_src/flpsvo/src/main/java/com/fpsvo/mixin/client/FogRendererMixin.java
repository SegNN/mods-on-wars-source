package com.fpsvo.mixin.client;

import com.fpsvo.client.SvoClient;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.FogRenderer.FogMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {FogRenderer.class},
   priority = 1500
)
public class FogRendererMixin {
   @Inject(
      method = {"setupFog(Lnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/FogRenderer$FogMode;FZF)V", "m_234172_"},
      at = {@At("TAIL")},
      remap = false,
      require = 0
   )
   private static void fpsvo$winterFog(Camera var0, FogMode var1, float var2, boolean var3, float var4, CallbackInfo var5) {
      SvoClient.reapplyFog(var1);
   }
}
