package ivf.forge.client.particle;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.forge.client.IrisCompat;
import ivf.forge.client.IvfClientEvents;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;

public final class SourceParticleRenderTypes {
   static final int ADDITIVE_LIGHT = 256;
   static final ParticleRenderType SURFACE = spritePass("IVF_SOURCE_SURFACE");
   static final ParticleRenderType TRANSLUCENT = spritePass("IVF_SOURCE_TRANSLUCENT");
   static final float FAR_FOG = 5000.0F;
   private static float fogStart;
   private static float fogEnd;
   private static boolean fogFar;

   private SourceParticleRenderTypes() {
   }

   static RenderType model(ResourceLocation texture, boolean opaque) {
      return IrisCompat.shaderPackInUse()
         ? SourceParticleRenderTypes.PackModelPass.get(texture, true)
         : (opaque ? SourceParticleRenderTypes.ModelPass.opaque(texture) : SourceParticleRenderTypes.ModelPass.get(texture));
   }

   static RenderType batchedModel(ResourceLocation texture, boolean opaque) {
      return IrisCompat.shaderPackInUse()
         ? SourceParticleRenderTypes.PackModelPass.get(texture, false)
         : (opaque ? SourceParticleRenderTypes.ModelPass.opaque(texture) : SourceParticleRenderTypes.ModelPass.batched(texture));
   }

   private static void farFog() {
      fogStart = RenderSystem.getShaderFogStart();
      fogEnd = RenderSystem.getShaderFogEnd();
      fogFar = fogEnd >= 48.0F && fogEnd < 5000.0F;
      if (fogFar) {
         RenderSystem.setShaderFogEnd(5000.0F);
      }
   }

   private static void nearFog() {
      if (fogFar) {
         RenderSystem.setShaderFogStart(fogStart);
         RenderSystem.setShaderFogEnd(fogEnd);
         fogFar = false;
      }
   }

   public static List<ParticleRenderType> ordered(List<ParticleRenderType> vanilla) {
      ArrayList<ParticleRenderType> order = new ArrayList<>(vanilla.size() + 2);
      order.add(SURFACE);
      order.addAll(vanilla);
      order.add(TRANSLUCENT);
      return order;
   }

   private static ParticleRenderType spritePass(final String name) {
      return new ParticleRenderType() {
         public void begin(BufferBuilder b, TextureManager t) {
            Minecraft.getInstance().gameRenderer.lightTexture().turnOnLightLayer();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(IrisCompat.shaderPackInUse());
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
            if (IrisCompat.shaderPackInUse()) {
               PackParticleSprites.begin();
               RenderSystem.setShader(IrisCompat::particleShader);
            } else {
               RenderSystem.setShader(IvfClientEvents::sourceParticleShader);
               SourceParticleRenderTypes.farFog();
            }

            RenderSystem.setShaderTexture(0, new ResourceLocation("minecraft", "textures/atlas/particles.png"));
            b.begin(Mode.QUADS, DefaultVertexFormat.PARTICLE);
         }

         public void end(Tesselator t) {
            if (PackParticleSprites.active()) {
               PackParticleSprites.end(t);
            } else {
               if (!SourceParticleOrder.sorted()) {
                  t.getBuilder().setQuadSorting(RenderSystem.getVertexSorting());
               }

               t.end();
            }

            SourceParticleRenderTypes.nearFog();
            RenderSystem.depthMask(true);
            RenderSystem.defaultBlendFunc();
         }

         @Override
         public String toString() {
            return name;
         }
      };
   }

   private static final class ModelPass extends RenderType {
      private static final Map<ResourceLocation, RenderType> TYPES = new HashMap<>();
      private static final Map<ResourceLocation, RenderType> BATCHED = new HashMap<>();
      private static final Map<ResourceLocation, RenderType> OPAQUE = new HashMap<>();

      private ModelPass() {
         super("unused", DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 256, false, false, () -> {}, () -> {});
      }

      static RenderType get(ResourceLocation texture) {
         return TYPES.computeIfAbsent(texture, t -> createPass(t, true));
      }

      static RenderType batched(ResourceLocation texture) {
         return BATCHED.computeIfAbsent(texture, t -> createPass(t, false));
      }

      static RenderType opaque(ResourceLocation texture) {
         return OPAQUE.computeIfAbsent(texture, t -> createPass(t, false, true));
      }

      private static RenderType createPass(ResourceLocation t, boolean sorted) {
         return createPass(t, sorted, false);
      }

      private static RenderType createPass(ResourceLocation t, boolean sorted, boolean opaque) {
         return create(
            "ivf_source_particle_model",
            DefaultVertexFormat.NEW_ENTITY,
            Mode.QUADS,
            256,
            false,
            sorted,
            CompositeState.builder()
               .setShaderState(new ShaderStateShard(GameRenderer::getRendertypeEntityTranslucentShader))
               .setTextureState(new TextureStateShard(t, false, false))
               .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
               .setCullState(NO_CULL)
               .setLightmapState(LIGHTMAP)
               .setOverlayState(OVERLAY)
               .setDepthTestState(LEQUAL_DEPTH_TEST)
               .setWriteMaskState(opaque ? COLOR_DEPTH_WRITE : COLOR_WRITE)
               .createCompositeState(false)
         );
      }
   }

   private static final class PackModelPass extends RenderType {
      private static final Map<ResourceLocation, RenderType> TYPES = new HashMap<>();
      private static final Map<ResourceLocation, RenderType> BATCHED = new HashMap<>();

      private PackModelPass() {
         super("unused", DefaultVertexFormat.PARTICLE, Mode.QUADS, 256, false, false, () -> {}, () -> {});
      }

      static RenderType get(ResourceLocation texture, boolean sorted) {
         return (sorted ? TYPES : BATCHED)
            .computeIfAbsent(
               texture,
               t -> create(
                  "ivf_pack_particle_model",
                  DefaultVertexFormat.PARTICLE,
                  Mode.QUADS,
                  256,
                  false,
                  sorted,
                  CompositeState.builder()
                     .setShaderState(new ShaderStateShard(IrisCompat::particleShader))
                     .setTextureState(new TextureStateShard(t, false, false))
                     .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                     .setCullState(NO_CULL)
                     .setLightmapState(LIGHTMAP)
                     .setDepthTestState(LEQUAL_DEPTH_TEST)
                     .setWriteMaskState(COLOR_DEPTH_WRITE)
                     .createCompositeState(false)
               )
            );
      }
   }
}
