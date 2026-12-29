package me.cortex.voxy.client.core.rendering.util;

import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL33;
import org.lwjgl.opengl.GL45;

public class LightMapHelper {
   public static void bind(int lightingIndex) {
      GL33.glBindSampler(lightingIndex, 0);
      GL45.glBindTextureUnit(lightingIndex, getLightmapTextureId());
   }

   public static int getLightmapTextureId() {
      return Minecraft.getInstance().gameRenderer.lightTexture().lightTexture.getId();
   }
}
