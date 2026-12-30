package com.fpsvo.mixin.client;

import com.fpsvo.client.SvoClient;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LevelRenderer.class})
public class LevelRendererSnowMixin {
   @Inject(
      method = {"renderSnowAndRain", "m_109703_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void fpsvo$noSnowInCabin(LightTexture var1, float var2, double var3, double var5, double var7, CallbackInfo var9) {
      if (SvoClient.hideVanillaSnow()) {
         var9.cancel();
      }
   }
}
