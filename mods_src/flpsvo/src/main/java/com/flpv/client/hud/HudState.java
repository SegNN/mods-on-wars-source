package com.flpv.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;

public final class HudState {
   private HudState() {
   }

   public static void clean() {
      RenderSystem.disableScissor();
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(true);
      RenderSystem.colorMask(true, true, true, true);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.applyModelViewMatrix();
   }
}
