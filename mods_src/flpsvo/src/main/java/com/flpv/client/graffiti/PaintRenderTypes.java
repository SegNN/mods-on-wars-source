package com.flpv.client.graffiti;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.resources.ResourceLocation;

final class PaintRenderTypes extends RenderType {
   private PaintRenderTypes(String var1, VertexFormat var2, Mode var3, int var4, boolean var5, boolean var6, Runnable var7, Runnable var8) {
      super(var1, var2, var3, var4, var5, var6, var7, var8);
   }

   static RenderType paint(ResourceLocation var0) {
      return create(
         "flpv_paint",
         DefaultVertexFormat.NEW_ENTITY,
         Mode.TRIANGLES,
         256,
         false,
         false,
         CompositeState.builder()
            .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
            .setTextureState(new TextureStateShard(var0, false, false))
            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
            .setCullState(NO_CULL)
            .setLightmapState(LIGHTMAP)
            .setOverlayState(OVERLAY)
            .setLayeringState(POLYGON_OFFSET_LAYERING)
            .setWriteMaskState(COLOR_WRITE)
            .createCompositeState(false)
      );
   }
}
