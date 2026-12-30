package com.flpv.client.screens;

import com.flpv.client.ui.MineText;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.platform.NativeImage.InternalGlFormat;
import com.mojang.blaze3d.shaders.BlendMode;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL30C;

final class FPLoadGl implements FPLoadPen {
   private static final int TEXTURE = 3553;
   private static final int BGRA = 32993;
   private static final int WORDS = 33639;
   private static final BlendMode NONE = new BlendMode();
   private static final BlendMode PLAIN = new BlendMode(770, 771, 32774);
   private final BufferBuilder quads = new BufferBuilder(16384);
   private GuiGraphics g;
   private float px = 1.0F;
   private boolean textured;
   private int mode;
   private int thin = 1;

   void open(GuiGraphics var1, float var2) {
      this.g = var1;
      this.px = 1.0F / var2;
      if (this.quads.building()) {
         this.quads.discard();
      }

      PoseStack var3 = var1.pose();
      var3.pushPose();
      var3.setIdentity();
      var3.scale(this.px, this.px, 1.0F);
      NONE.apply();
      PLAIN.apply();
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(false);
      RenderSystem.disableCull();
   }

   void close() {
      this.g.pose().popPose();
      this.g = null;
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableBlend();
      RenderSystem.enableCull();
      RenderSystem.depthMask(true);
      RenderSystem.enableDepthTest();
   }

   private static void blend(int var0) {
      RenderSystem.enableBlend();
      if (var0 == 1) {
         RenderSystem.blendFuncSeparate(SourceFactor.ONE, DestFactor.ONE, SourceFactor.ZERO, DestFactor.ONE);
      } else if (var0 == 2) {
         RenderSystem.blendFuncSeparate(SourceFactor.ZERO, DestFactor.SRC_COLOR, SourceFactor.ZERO, DestFactor.ONE);
      } else {
         RenderSystem.blendFuncSeparate(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ZERO, DestFactor.ONE);
      }
   }

   @Override
   public void sheet(FPLoadArt.Sheet var1, int var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10, int var11) {
      this.picture(
         var1.id,
         var2,
         var3,
         var4,
         var5,
         var6,
         var7,
         var8,
         var9,
         var10,
         (var11 >> 16 & 0xFF) / 255.0F,
         (var11 >> 8 & 0xFF) / 255.0F,
         (var11 & 0xFF) / 255.0F,
         (var11 >>> 24) / 255.0F
      );
   }

   void picture(
      int var1,
      int var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12,
      float var13,
      float var14
   ) {
      blend(var2);
      RenderSystem.setShader(GameRenderer::getPositionTexShader);
      RenderSystem.setShaderTexture(0, var1);
      RenderSystem.setShaderColor(var11, var12, var13, var14);
      this.quads.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
      this.quads.vertex(var3 * this.px, var4 * this.px, 0.0).uv(var7, var8).endVertex();
      this.quads.vertex(var3 * this.px, var6 * this.px, 0.0).uv(var7, var10).endVertex();
      this.quads.vertex(var5 * this.px, var6 * this.px, 0.0).uv(var9, var10).endVertex();
      this.quads.vertex(var5 * this.px, var4 * this.px, 0.0).uv(var9, var8).endVertex();
      BufferUploader.drawWithShader(this.quads.end());
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
   }

   @Override
   public void begin(FPLoadArt.Sheet var1, int var2, int var3) {
      this.mode = var2;
      this.thin = Math.max(1, var3);
      this.textured = var1 != null;
      if (this.textured) {
         RenderSystem.setShaderTexture(0, var1.id);
      }

      this.quads.begin(Mode.QUADS, this.textured ? DefaultVertexFormat.POSITION_TEX_COLOR : DefaultVertexFormat.POSITION_COLOR);
   }

   private void corner(float var1, float var2, float var3, float var4, int var5) {
      this.quads.vertex(var1 * this.px, var2 * this.px, 0.0);
      if (this.textured) {
         this.quads.uv(var3, var4);
      }

      this.quads.color(var5 >> 16 & 0xFF, var5 >> 8 & 0xFF, var5 & 0xFF, Math.min(255, (var5 >>> 24) * this.thin)).endVertex();
   }

   @Override
   public void quad(float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, int var9, int var10, int var11, int var12) {
      this.corner(var1, var2, var5, var6, var9);
      this.corner(var1, var4, var5, var8, var12);
      this.corner(var3, var4, var7, var8, var11);
      this.corner(var3, var2, var7, var6, var10);
   }

   @Override
   public void turned(float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10, int var11) {
      float var12 = (float)Math.cos(var5);
      float var13 = (float)Math.sin(var5);
      float var14 = var3 * var12;
      float var15 = var3 * var13 * var6;
      float var16 = -var4 * var13;
      float var17 = var4 * var12 * var6;
      this.corner(var1 - var14 - var16, var2 - var15 - var17, var7, var8, var11);
      this.corner(var1 - var14 + var16, var2 - var15 + var17, var7, var10, var11);
      this.corner(var1 + var14 + var16, var2 + var15 + var17, var9, var10, var11);
      this.corner(var1 + var14 - var16, var2 + var15 - var17, var9, var8, var11);
   }

   @Override
   public void end() {
      blend(this.mode);
      RenderSystem.setShader(this.textured ? GameRenderer::getPositionTexColorShader : GameRenderer::getPositionColorShader);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F / this.thin);
      BufferUploader.drawWithShader(this.quads.end());
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
   }

   @Override
   public void text(String var1, float var2, float var3, int var4, int var5, boolean var6) {
      MineText.draw(this.g, var1, var2, var3, var4 * 10.0F, 1.0F, var5, var6);
   }

   @Override
   public float width(String var1, int var2) {
      return MineText.width(var1, var2 * 10.0F, 1.0F);
   }

   static void take(FPLoadArt.Sheet var0) {
      if (var0.id < 0 && var0.argb != null) {
         int var1 = TextureUtil.generateTextureId();
         TextureUtil.prepareImage(InternalGlFormat.RGBA, var1, var0.mips ? 2 : 0, var0.w, var0.h);
         GlStateManager._pixelStore(3314, 0);
         GlStateManager._pixelStore(3315, 0);
         GlStateManager._pixelStore(3316, 0);
         GlStateManager._pixelStore(3317, 4);
         GL11C.glTexSubImage2D(3553, 0, 0, 0, var0.w, var0.h, 32993, 33639, var0.argb);
         if (var0.mips) {
            GL30C.glGenerateMipmap(3553);
         }

         GlStateManager._texParameter(3553, 10242, 10497);
         GlStateManager._texParameter(3553, 10243, 33071);
         GlStateManager._texParameter(3553, 10241, var0.mips ? 9987 : 9729);
         GlStateManager._texParameter(3553, 10240, 9729);
         GlStateManager._bindTexture(0);
         var0.id = var1;
         var0.argb = null;
      }
   }

   static void drop(FPLoadArt.Sheet var0) {
      if (var0.id >= 0) {
         TextureUtil.releaseTextureId(var0.id);
      }

      var0.id = -1;
      var0.argb = null;
   }
}
