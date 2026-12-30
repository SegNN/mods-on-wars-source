package ivf.forge.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.render.scene.RenderAssembly;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.resources.ResourceLocation;

final class IvfRenderTypes extends RenderType {
   private static final Map<RenderAssembly.Material, RenderType> TYPES = new HashMap<>();

   private IvfRenderTypes() {
      super("unused", DefaultVertexFormat.POSITION, Mode.TRIANGLES, 256, false, false, () -> {}, () -> {});
   }

   static void invalidate() {
      TYPES.clear();
   }

   static RenderType forMaterial(RenderAssembly.Material material) {
      if (TYPES.size() >= 512 && !TYPES.containsKey(material)) {
         throw new IllegalStateException("IVF material budget exceeded");
      } else {
         return TYPES.computeIfAbsent(
            material,
            m -> {
               boolean translucent = m.pass() == RenderAssembly.Pass.TRANSLUCENT;
               CompositeState state = CompositeState.builder()
                  .setShaderState(new ShaderStateShard(() -> IvfClientEvents.shader(translucent)))
                  .setTextureState(new TextureStateShard(new ResourceLocation(m.texture()), false, false))
                  .setLightmapState(LIGHTMAP)
                  .setCullState(m.doubleSided() ? NO_CULL : CULL)
                  .setDepthTestState(LEQUAL_DEPTH_TEST)
                  .setTransparencyState(translucent ? TRANSLUCENT_TRANSPARENCY : NO_TRANSPARENCY)
                  .setWriteMaskState(translucent ? COLOR_WRITE : COLOR_DEPTH_WRITE)
                  .createCompositeState(false);
               return create("ivf_mesh", DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL, Mode.TRIANGLES, 256, false, false, state);
            }
         );
      }
   }
}
