package me.cortex.voxy.client.core;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.function.BooleanSupplier;
import me.cortex.voxy.client.config.VoxyConfig;
import me.cortex.voxy.client.core.gl.GlFramebuffer;
import me.cortex.voxy.client.core.gl.GlTexture;
import me.cortex.voxy.client.core.rendering.Viewport;
import me.cortex.voxy.client.core.rendering.hierachical.AsyncNodeManager;
import me.cortex.voxy.client.core.rendering.hierachical.HierarchicalOcclusionTraverser;
import me.cortex.voxy.client.core.rendering.hierachical.NodeCleaner;
import me.cortex.voxy.client.core.rendering.post.FullscreenBlit;
import me.cortex.voxy.client.core.util.GPUTiming;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL14C;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.opengl.GL45C;

public class NormalRenderPipeline extends AbstractRenderPipeline {
   private GlTexture colourTex;
   private GlTexture colourSSAOTex;
   private final GlFramebuffer fbSSAO = new GlFramebuffer();
   private final boolean useEnvFog = VoxyConfig.CONFIG.renderVanillaFog;
   private final FullscreenBlit finalBlit = new FullscreenBlit(
      "voxy:post/blit_texture_depth_cutout.frag", a -> a.defineIf("USE_ENV_FOG", this.useEnvFog).define("EMIT_COLOUR")
   );
   private final SSAO ssao = SSAO.createSSAO(VoxyConfig.CONFIG.getSSAOMode());

   protected NormalRenderPipeline(AsyncNodeManager nodeManager, NodeCleaner nodeCleaner, HierarchicalOcclusionTraverser traversal, BooleanSupplier frexSupplier) {
      super(nodeManager, nodeCleaner, traversal, frexSupplier, false);
   }

   @Override
   protected int setup(Viewport<?> viewport, int sourceFB, int srcWidth, int srcHeight) {
      if (this.colourTex == null || this.colourTex.getHeight() != viewport.height || this.colourTex.getWidth() != viewport.width) {
         if (this.colourTex != null) {
            this.colourTex.free();
            this.colourSSAOTex.free();
         }

         this.fb.resize(viewport.width, viewport.height);
         this.colourTex = new GlTexture().store(32856, 1, viewport.width, viewport.height);
         this.colourSSAOTex = new GlTexture().store(32856, 1, viewport.width, viewport.height);
         this.fb.framebuffer.bind(36064, this.colourTex).verify();
         this.fbSSAO.bind(this.fb.getDepthAttachmentType(), this.fb.getDepthTex()).bind(36064, this.colourSSAOTex).verify();
         GL45C.glTextureParameterf(this.colourTex.id, 10241, 9728.0F);
         GL45C.glTextureParameterf(this.colourTex.id, 10240, 9728.0F);
         GL45C.glTextureParameterf(this.colourSSAOTex.id, 10241, 9728.0F);
         GL45C.glTextureParameterf(this.colourSSAOTex.id, 10240, 9728.0F);
         GL45C.glTextureParameterf(this.fb.getDepthTex().id, 37098, 6402.0F);
      }

      this.initDepthStencil(sourceFB, this.fb.framebuffer.id, viewport.width, viewport.height, viewport.width, viewport.height);
      return this.fb.getDepthTex().id;
   }

   @Override
   protected void postOpaquePreTranslucent(Viewport<?> viewport, int sourceFrameBuffer) {
      GPUTiming.INSTANCE.marker("ao");
      this.ssao.computeSSAO(viewport, this.colourSSAOTex, this.colourTex, this.fb.getDepthTex(), sourceFrameBuffer);
      GL33C.glBindFramebuffer(36160, this.fbSSAO.id);
   }

   @Override
   protected void finish(Viewport<?> viewport, int sourceFrameBuffer, int srcWidth, int srcHeight) {
      this.finalBlit.bind();
      float fogStart = RenderSystem.getShaderFogStart();
      float fogEnd = RenderSystem.getShaderFogEnd();
      float[] fogColor = RenderSystem.getShaderFogColor();
      float renderDistance = Minecraft.getInstance().gameRenderer.getRenderDistance();
      boolean fogCoversAllRendering = fogEnd < renderDistance;
      if (this.useEnvFog) {
         if (Math.abs(fogEnd - fogStart) > 1.0F) {
            float invEndFogDelta = 1.0F / (fogEnd - fogStart);
            float endDistance = Math.max(renderDistance, 320.0F);
            endDistance *= (float)Math.sqrt(3.0);
            float startDelta = -fogStart * invEndFogDelta;
            float clampedDist = Mth.clamp(endDistance * invEndFogDelta + startDelta, 0.0F, 1.0F);
            GL20C.glUniform4f(4, invEndFogDelta, startDelta, clampedDist, 0.0F);
            GL20C.glUniform4f(5, fogColor[0], fogColor[1], fogColor[2], 1.0F);
         } else {
            GL20C.glUniform4f(4, 0.0F, 0.0F, 0.0F, 0.0F);
            GL20C.glUniform4f(5, 0.0F, 0.0F, 0.0F, 0.0F);
         }
      }

      GL45C.glBindTextureUnit(3, this.colourSSAOTex.id);
      if (!fogCoversAllRendering) {
         GL11C.glEnable(3042);
         GL14C.glBlendFuncSeparate(770, 771, 1, 771);
         AbstractRenderPipeline.transformBlitDepth(
            this.finalBlit, this.fb.getDepthTex().id, sourceFrameBuffer, viewport, new Matrix4f(viewport.vanillaProjection).mul(viewport.modelView)
         );
         GL11C.glDisable(3042);
      } else {
         GL11C.glDisable(2960);
         GL11C.glDisable(2929);
      }
   }

   @Override
   public void setupAndBindOpaque(Viewport<?> viewport) {
      this.fb.bind();
   }

   @Override
   public void setupAndBindTranslucent(Viewport<?> viewport) {
      GL33C.glBindFramebuffer(36160, this.fbSSAO.id);
   }

   @Override
   public void free() {
      this.finalBlit.delete();
      this.ssao.free();
      this.fbSSAO.free();
      if (this.colourTex != null) {
         this.colourTex.free();
         this.colourSSAOTex.free();
      }

      super.free0();
   }

   @Override
   public void addDebug(List<String> debug) {
      super.addDebug(debug);
      this.ssao.addDebugInfo(debug);
   }
}
