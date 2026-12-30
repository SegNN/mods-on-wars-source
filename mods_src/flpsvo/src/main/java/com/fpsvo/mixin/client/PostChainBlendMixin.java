package com.fpsvo.mixin.client;

import com.mojang.blaze3d.shaders.BlendMode;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.PostChain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({PostChain.class})
public class PostChainBlendMixin {
   @Inject(
      method = {"process", "m_110023_"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private void fpsvo$opaque(float var1, CallbackInfo var2) {
      new BlendMode().apply();
      RenderSystem.disableBlend();
   }
}
