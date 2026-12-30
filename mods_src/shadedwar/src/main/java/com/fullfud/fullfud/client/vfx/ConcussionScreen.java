package com.fullfud.fullfud.client.vfx;

import com.fullfud.fullfud.client.sound.ConcussionEffect;
import com.fullfud.fullfud.core.ModLog;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

@OnlyIn(Dist.CLIENT)
public final class ConcussionScreen {
   private static final ResourceLocation VIGNETTE = new ResourceLocation("textures/misc/vignette.png");
   private static final int DOWNSCALE = 4;
   private static TextureTarget small;
   private static boolean failed;

   private ConcussionScreen() {
   }

   public static void render(GuiGraphics graphics, float partialTick) {
      if (!failed && ConcussionEffect.isActive() && (Boolean)FullfudClientConfig.CLIENT.blastStunVisual.get()) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft.player != null && !minecraft.player.isSpectator()) {
            float blur = ConcussionEffect.blurAmount(partialTick);
            float tunnel = ConcussionEffect.tunnelAmount(partialTick);
            float white = ConcussionEffect.whiteoutAmount(partialTick);
            if (!(blur <= 0.02F) || !(tunnel <= 0.01F) || !(white <= 0.01F)) {
               int width = graphics.guiWidth();
               int height = graphics.guiHeight();
               graphics.flush();
               boolean depth = GL11.glIsEnabled(2929);
               boolean blend = GL11.glIsEnabled(3042);
               boolean depthMask = GL11.glGetBoolean(2930);
               int srcRgb = GL11.glGetInteger(32969);
               int dstRgb = GL11.glGetInteger(32968);
               int srcAlpha = GL11.glGetInteger(32971);
               int dstAlpha = GL11.glGetInteger(32970);

               try {
                  RenderSystem.disableDepthTest();
                  RenderSystem.depthMask(false);
                  if (blur > 0.02F) {
                     drawBlur(minecraft, graphics, width, height, blur, ConcussionEffect.doubleVision(partialTick));
                  }

                  if (tunnel > 0.01F) {
                     drawTunnel(graphics, width, height, tunnel);
                  }

                  if (white > 0.01F) {
                     RenderSystem.enableBlend();
                     RenderSystem.defaultBlendFunc();
                     graphics.fill(0, 0, width, height, Math.round(Math.min(1.0F, white) * 255.0F) << 24 | 15658470);
                     graphics.flush();
                  }
               } catch (Throwable var19) {
                  failed = true;
                  ModLog.warn("[FULLFUD] Concussion screen failed; it stays off for this session", var19);
               } finally {
                  RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                  GlStateManager._blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
                  if (blend) {
                     RenderSystem.enableBlend();
                  } else {
                     RenderSystem.disableBlend();
                  }

                  RenderSystem.depthMask(depthMask);
                  if (depth) {
                     RenderSystem.enableDepthTest();
                  } else {
                     RenderSystem.disableDepthTest();
                  }
               }
            }
         }
      } else {
         release();
      }
   }

   private static void drawBlur(Minecraft minecraft, GuiGraphics graphics, int width, int height, float blur, float offsetPixels) {
      RenderTarget main = minecraft.getMainRenderTarget();
      int w = Math.max(1, main.width / 4);
      int h = Math.max(1, main.height / 4);
      if (small == null || small.width != w || small.height != h) {
         if (small != null) {
            small.destroyBuffers();
         }

         small = new TextureTarget(w, h, false, Minecraft.ON_OSX);
         small.setFilterMode(9729);
      }

      boolean scissor = GL11.glIsEnabled(3089);
      GlStateManager._disableScissorTest();
      GlStateManager._glBindFramebuffer(36008, main.frameBufferId);
      GlStateManager._glBindFramebuffer(36009, small.frameBufferId);
      GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, w, h, 16384, 9729);
      main.bindWrite(true);
      if (scissor) {
         GlStateManager._enableScissorTest();
      }

      float guiOffset = offsetPixels * width / Math.max(1.0F, (float)main.width);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShader(GameRenderer::getPositionTexShader);
      RenderSystem.setShaderTexture(0, small.getColorTextureId());
      Matrix4f pose = graphics.pose().last().pose();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, Math.min(0.85F, blur));
      quad(pose, -guiOffset, width, height);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, Math.min(0.45F, blur * 0.5F));
      quad(pose, guiOffset, width, height);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
   }

   private static void quad(Matrix4f pose, float dx, int width, int height) {
      BufferBuilder builder = Tesselator.getInstance().getBuilder();
      builder.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
      builder.vertex(pose, dx, height, 0.0F).uv(0.0F, 0.0F).endVertex();
      builder.vertex(pose, width + dx, height, 0.0F).uv(1.0F, 0.0F).endVertex();
      builder.vertex(pose, width + dx, 0.0F, 0.0F).uv(1.0F, 1.0F).endVertex();
      builder.vertex(pose, dx, 0.0F, 0.0F).uv(0.0F, 1.0F).endVertex();
      BufferUploader.drawWithShader(builder.end());
   }

   private static void drawTunnel(GuiGraphics graphics, int width, int height, float amount) {
      RenderSystem.enableBlend();
      RenderSystem.blendFuncSeparate(SourceFactor.ZERO, DestFactor.ONE_MINUS_SRC_COLOR, SourceFactor.ONE, DestFactor.ZERO);
      float first = Math.min(1.0F, amount * 1.6F);
      graphics.setColor(first, first, first, 1.0F);
      graphics.blit(VIGNETTE, 0, 0, -90, 0.0F, 0.0F, width, height, width, height);
      if (amount > 0.5F) {
         float second = (amount - 0.5F) * 2.0F;
         graphics.setColor(second, second, second, 1.0F);
         graphics.blit(VIGNETTE, 0, 0, -90, 0.0F, 0.0F, width, height, width, height);
      }

      graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.defaultBlendFunc();
   }

   private static void release() {
      if (small != null) {
         small.destroyBuffers();
         small = null;
      }
   }
}
