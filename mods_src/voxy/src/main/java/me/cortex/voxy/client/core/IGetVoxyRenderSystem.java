package me.cortex.voxy.client.core;

import net.minecraft.client.Minecraft;

public interface IGetVoxyRenderSystem {
   VoxyRenderSystem voxy$getRenderSystem();

   void voxy$shutdownRenderer();

   void voxy$createRenderer();

   static VoxyRenderSystem getNullable() {
      IGetVoxyRenderSystem lr = (IGetVoxyRenderSystem)Minecraft.getInstance().levelRenderer;
      return lr == null ? null : lr.voxy$getRenderSystem();
   }
}
