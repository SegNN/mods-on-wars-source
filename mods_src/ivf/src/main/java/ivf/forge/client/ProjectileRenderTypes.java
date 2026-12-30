package ivf.forge.client;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderStateShard.TransparencyStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.resources.ResourceLocation;

final class ProjectileRenderTypes extends RenderType {
   private static final Map<ProjectileRenderTypes.Key, RenderType> TYPES = new HashMap<>();
   private static final Map<ProjectileRenderTypes.GlowKey, RenderType> PACK_GLOW = new HashMap<>();
   private static final RenderType GLOW = create(
      "ivf_atgm_glow",
      DefaultVertexFormat.NEW_ENTITY,
      Mode.QUADS,
      256,
      false,
      true,
      CompositeState.builder()
         .setShaderState(new ShaderStateShard(IvfClientEvents::projectileShader))
         .setTextureState(new TextureStateShard(AtgmClient.GLOW_TEXTURE, false, false))
         .setCullState(NO_CULL)
         .setLightmapState(LIGHTMAP)
         .setOverlayState(OVERLAY)
         .setDepthTestState(LEQUAL_DEPTH_TEST)
         .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
         .setWriteMaskState(COLOR_WRITE)
         .createCompositeState(false)
   );
   private static final RenderType WIRE = create(
      "ivf_atgm_wire",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      4096,
      false,
      true,
      CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).createCompositeState(false)
   );
   private static final RenderType PACK_WIRE = create(
      "ivf_atgm_wire_pack",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      4096,
      false,
      false,
      CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false)
   );
   private static final RenderType TRACER = create(
      "ivf_tracer",
      DefaultVertexFormat.NEW_ENTITY,
      Mode.QUADS,
      2048,
      false,
      true,
      CompositeState.builder()
         .setShaderState(new ShaderStateShard(IvfClientEvents::projectileShader))
         .setTextureState(new TextureStateShard(TracerClient.TEXTURE, true, false))
         .setCullState(NO_CULL)
         .setLightmapState(LIGHTMAP)
         .setOverlayState(OVERLAY)
         .setDepthTestState(LEQUAL_DEPTH_TEST)
         .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
         .setWriteMaskState(COLOR_WRITE)
         .createCompositeState(false)
   );
   private static final RenderType TRACER_HOT = create(
      "ivf_tracer_hot",
      DefaultVertexFormat.NEW_ENTITY,
      Mode.QUADS,
      1024,
      false,
      false,
      CompositeState.builder()
         .setShaderState(new ShaderStateShard(GameRenderer::getRendertypeEyesShader))
         .setTextureState(new TextureStateShard(TracerClient.TEXTURE, true, false))
         .setCullState(NO_CULL)
         .setDepthTestState(LEQUAL_DEPTH_TEST)
         .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
         .setWriteMaskState(COLOR_DEPTH_WRITE)
         .createCompositeState(false)
   );
   private static final TransparencyStateShard ADDED_PREMULTIPLIED = new TransparencyStateShard("ivf_added_premultiplied", () -> {
      RenderSystem.enableBlend();
      RenderSystem.blendFuncSeparate(SourceFactor.ONE, DestFactor.ONE, SourceFactor.ZERO, DestFactor.ONE);
   }, () -> {
      RenderSystem.disableBlend();
      RenderSystem.defaultBlendFunc();
   });
   private static final RenderType TRACER_SOFT = create(
      "ivf_tracer_soft",
      DefaultVertexFormat.PARTICLE,
      Mode.QUADS,
      1024,
      false,
      true,
      CompositeState.builder()
         .setShaderState(new ShaderStateShard(IrisCompat::particleShader))
         .setTextureState(new TextureStateShard(TracerClient.TEXTURE, true, false))
         .setCullState(NO_CULL)
         .setLightmapState(LIGHTMAP)
         .setDepthTestState(LEQUAL_DEPTH_TEST)
         .setTransparencyState(ADDED_PREMULTIPLIED)
         .setWriteMaskState(COLOR_DEPTH_WRITE)
         .createCompositeState(false)
   );

   private ProjectileRenderTypes() {
      super("unused", DefaultVertexFormat.NEW_ENTITY, Mode.TRIANGLES, 256, false, false, () -> {}, () -> {});
   }

   static RenderType packGlow(ResourceLocation texture, Mode mode) {
      return PACK_GLOW.computeIfAbsent(
         new ProjectileRenderTypes.GlowKey(texture, mode),
         key -> create(
            "ivf_pack_glow",
            DefaultVertexFormat.NEW_ENTITY,
            mode,
            1024,
            false,
            false,
            CompositeState.builder()
               .setShaderState(new ShaderStateShard(GameRenderer::getRendertypeEyesShader))
               .setTextureState(new TextureStateShard(texture, false, false))
               .setCullState(NO_CULL)
               .setDepthTestState(LEQUAL_DEPTH_TEST)
               .setTransparencyState(NO_TRANSPARENCY)
               .setWriteMaskState(COLOR_DEPTH_WRITE)
               .createCompositeState(false)
         )
      );
   }

   static RenderType light(ResourceLocation texture, boolean flare) {
      return TYPES.computeIfAbsent(
         new ProjectileRenderTypes.Key(texture, flare),
         key -> {
            CompositeState state = CompositeState.builder()
               .setShaderState(new ShaderStateShard(IvfClientEvents::projectileShader))
               .setTextureState(new TextureStateShard(texture, false, false))
               .setCullState(CULL)
               .setLightmapState(LIGHTMAP)
               .setOverlayState(OVERLAY)
               .setDepthTestState(LEQUAL_DEPTH_TEST)
               .setTransparencyState(flare ? TRANSLUCENT_TRANSPARENCY : NO_TRANSPARENCY)
               .setWriteMaskState(flare ? COLOR_WRITE : COLOR_DEPTH_WRITE)
               .createCompositeState(false);
            return create("ivf_source_projectile_light", DefaultVertexFormat.NEW_ENTITY, Mode.TRIANGLES, 256, false, false, state);
         }
      );
   }

   static RenderType glow() {
      return IrisCompat.shaderPackInUse() ? packGlow(AtgmClient.GLOW_TEXTURE, Mode.QUADS) : GLOW;
   }

   static RenderType wire() {
      return IrisCompat.shaderPackInUse() ? PACK_WIRE : WIRE;
   }

   static RenderType tracer() {
      return TRACER;
   }

   static RenderType tracerHot() {
      return TRACER_HOT;
   }

   static RenderType tracerSoft() {
      return TRACER_SOFT;
   }

   private record GlowKey(ResourceLocation texture, Mode mode) {
   }

   private record Key(ResourceLocation texture, boolean flare) {
   }
}
