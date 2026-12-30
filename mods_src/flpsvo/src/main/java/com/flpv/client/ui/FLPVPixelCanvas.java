package com.flpv.client.ui;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public final class FLPVPixelCanvas {
   private final GuiGraphics graphics;
   private final double guiScale;
   public float alpha = 1.0F;
   public final float k;
   public final int originX;
   public final int originY;
   public final int designW;
   public final int designH;
   public final int fbW;
   public final int fbH;
   public static final double FIT = 0.97;
   public float textScale = 1.0F;
   public boolean playerFont = false;

   private FLPVPixelCanvas(GuiGraphics var1, int var2, int var3, double var4, double var6, boolean var8) {
      Window var9 = Minecraft.getInstance().getWindow();
      this.graphics = var1;
      this.guiScale = var9.getGuiScale();
      this.fbW = var9.getWidth();
      this.fbH = var9.getHeight();
      this.designW = var2;
      this.designH = var3;
      double var10 = this.fbW * var4 / var2;
      double var12 = this.fbH * var6 / var3;
      double var14 = Math.min(var10, var12);
      this.k = var8 ? (float)Math.max(1.0, Math.floor(var14 * 2.0) / 2.0) : (float)Math.max(1.0, Math.floor(var14));
      this.originX = Math.round((this.fbW - var2 * this.k) / 2.0F);
      this.originY = Math.round((this.fbH - var3 * this.k) / 2.0F);
   }

   private FLPVPixelCanvas(GuiGraphics var1, int var2, int var3, int var4, int var5, float var6) {
      Window var7 = Minecraft.getInstance().getWindow();
      this.graphics = var1;
      this.guiScale = var7.getGuiScale();
      this.fbW = var7.getWidth();
      this.fbH = var7.getHeight();
      this.designW = var2;
      this.designH = var3;
      this.k = Math.max(1.0F, var6);
      this.originX = var4;
      this.originY = var5;
   }

   public static FLPVPixelCanvas anchored(GuiGraphics var0, int var1, int var2, int var3, int var4, float var5) {
      return new FLPVPixelCanvas(var0, var3, var4, var1, var2, var5);
   }

   public static FLPVPixelCanvas of(GuiGraphics var0, int var1, int var2, double var3, double var5) {
      return new FLPVPixelCanvas(var0, var1, var2, var3, var5, false);
   }

   public static FLPVPixelCanvas ofHalf(GuiGraphics var0, int var1, int var2, double var3, double var5) {
      return new FLPVPixelCanvas(var0, var1, var2, var3, var5, true);
   }

   public static FLPVPixelCanvas ofFit(GuiGraphics var0, int var1, int var2) {
      return ofHalf(var0, var1, var2, 0.97, 0.97);
   }

   public static FLPVPixelCanvas forInputFit(int var0, int var1) {
      return forInputHalf(var0, var1, 0.97, 0.97);
   }

   public static FLPVPixelCanvas forInput(int var0, int var1, double var2, double var4) {
      return new FLPVPixelCanvas(null, var0, var1, var2, var4, false);
   }

   public static FLPVPixelCanvas forInputHalf(int var0, int var1, double var2, double var4) {
      return new FLPVPixelCanvas(null, var0, var1, var2, var4, true);
   }

   public void begin() {
      PoseStack var1 = this.graphics.pose();
      var1.pushPose();
      var1.scale((float)(1.0 / this.guiScale), (float)(1.0 / this.guiScale), 1.0F);
      RenderSystem.disableCull();
   }

   public void end() {
      this.graphics.pose().popPose();
      RenderSystem.enableCull();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.disableBlend();
   }

   public GuiGraphics graphics() {
      return this.graphics;
   }

   public PoseStack pose() {
      return this.graphics.pose();
   }

   public double toDesignX(double var1) {
      return (var1 * this.guiScale - this.originX) / this.k;
   }

   public double toDesignY(double var1) {
      return (var1 * this.guiScale - this.originY) / this.k;
   }

   public boolean hit(double var1, double var3, float var5, float var6, float var7, float var8) {
      double var9 = this.toDesignX(var1);
      double var11 = this.toDesignY(var3);
      return var9 >= var5 && var9 < var5 + var7 && var11 >= var6 && var11 < var6 + var8;
   }

   private int px(float var1) {
      return this.originX + Math.round(var1 * this.k);
   }

   private int py(float var1) {
      return this.originY + Math.round(var1 * this.k);
   }

   public void rect(float var1, float var2, float var3, float var4, int var5) {
      var5 = withAlpha(var5, this.alpha);
      if ((var5 >>> 24 & 0xFF) != 0) {
         this.graphics.fill(this.px(var1), this.py(var2), this.px(var1 + var3), this.py(var2 + var4), var5);
      }
   }

   public void outline(float var1, float var2, float var3, float var4, float var5, int var6) {
      this.rect(var1, var2, var3, var5, var6);
      this.rect(var1, var2 + var4 - var5, var3, var5, var6);
      this.rect(var1, var2 + var5, var5, var4 - 2.0F * var5, var6);
      this.rect(var1 + var3 - var5, var2 + var5, var5, var4 - 2.0F * var5, var6);
   }

   public int thin() {
      return Math.max(1, Math.round(this.k / 2.5F));
   }

   public void outlineThin(float var1, float var2, float var3, float var4, int var5) {
      var5 = withAlpha(var5, this.alpha);
      if ((var5 >>> 24 & 0xFF) != 0) {
         int var6 = this.px(var1);
         int var7 = this.py(var2);
         int var8 = this.px(var1 + var3);
         int var9 = this.py(var2 + var4);
         int var10 = Math.min(this.thin(), Math.max(1, Math.min(var8 - var6, var9 - var7) / 2));
         this.graphics.fill(var6, var7, var8, var7 + var10, var5);
         this.graphics.fill(var6, var9 - var10, var8, var9, var5);
         this.graphics.fill(var6, var7 + var10, var6 + var10, var9 - var10, var5);
         this.graphics.fill(var8 - var10, var7 + var10, var8, var9 - var10, var5);
      }
   }

   public void frame(float var1, float var2, float var3, float var4, int var5, int var6) {
      this.rect(var1, var2, var3, var4, var5);
      this.outlineThin(var1, var2, var3, var4, var6);
   }

   public void hLine(float var1, float var2, float var3, int var4) {
      var4 = withAlpha(var4, this.alpha);
      if ((var4 >>> 24 & 0xFF) != 0) {
         int var5 = this.py(var2);
         this.graphics.fill(this.px(var1), var5, this.px(var1 + var3), var5 + this.thin(), var4);
      }
   }

   public void vLine(float var1, float var2, float var3, int var4) {
      var4 = withAlpha(var4, this.alpha);
      if ((var4 >>> 24 & 0xFF) != 0) {
         int var5 = this.px(var1);
         this.graphics.fill(var5, this.py(var2), var5 + this.thin(), this.py(var2 + var3), var4);
      }
   }

   public void brackets(float var1, float var2, float var3, float var4, float var5, int var6) {
      var6 = withAlpha(var6, this.alpha);
      if ((var6 >>> 24 & 0xFF) != 0) {
         int var7 = this.px(var1);
         int var8 = this.py(var2);
         int var9 = this.px(var1 + var3);
         int var10 = this.py(var2 + var4);
         int var11 = Math.max(2, Math.round(var5 * this.k));
         int var12 = this.thin() + (this.k >= 3.0F ? 1 : 0);
         this.graphics.fill(var7, var8, var7 + var11, var8 + var12, var6);
         this.graphics.fill(var7, var8 + var12, var7 + var12, var8 + var11, var6);
         this.graphics.fill(var9 - var11, var8, var9, var8 + var12, var6);
         this.graphics.fill(var9 - var12, var8 + var12, var9, var8 + var11, var6);
         this.graphics.fill(var7, var10 - var12, var7 + var11, var10, var6);
         this.graphics.fill(var7, var10 - var11, var7 + var12, var10 - var12, var6);
         this.graphics.fill(var9 - var11, var10 - var12, var9, var10, var6);
         this.graphics.fill(var9 - var12, var10 - var11, var9, var10 - var12, var6);
      }
   }

   public void bevelRect(float var1, float var2, float var3, float var4, int var5) {
      this.rect(var1 + 1.0F, var2, var3 - 2.0F, var4, var5);
      this.rect(var1, var2 + 1.0F, 1.0F, var4 - 2.0F, var5);
      this.rect(var1 + var3 - 1.0F, var2 + 1.0F, 1.0F, var4 - 2.0F, var5);
   }

   public void bevelOutline(float var1, float var2, float var3, float var4, int var5) {
      this.rect(var1 + 1.0F, var2, var3 - 2.0F, 1.0F, var5);
      this.rect(var1 + 1.0F, var2 + var4 - 1.0F, var3 - 2.0F, 1.0F, var5);
      this.rect(var1, var2 + 1.0F, 1.0F, var4 - 2.0F, var5);
      this.rect(var1 + var3 - 1.0F, var2 + 1.0F, 1.0F, var4 - 2.0F, var5);
   }

   public void line(float var1, float var2, float var3, float var4, float var5, int var6) {
      var6 = withAlpha(var6, this.alpha);
      float var7 = this.originX + var1 * this.k;
      float var8 = this.originY + var2 * this.k;
      float var9 = this.originX + var3 * this.k;
      float var10 = this.originY + var4 * this.k;
      float var11 = var9 - var7;
      float var12 = var10 - var8;
      float var13 = Mth.sqrt(var11 * var11 + var12 * var12);
      float var14 = Math.max(0.5F, var5 * this.k * 0.5F);
      float var15;
      float var16;
      if (var13 < 0.001F) {
         var15 = 0.0F;
         var16 = var14;
         var11 = var14;
         var12 = 0.0F;
         var13 = var14;
      } else {
         var15 = -var12 / var13 * var14;
         var16 = var11 / var13 * var14;
      }

      float var17 = var11 / var13 * var14;
      float var18 = var12 / var13 * var14;
      this.quad(
         var7 - var17 - var15,
         var8 - var18 - var16,
         var7 - var17 + var15,
         var8 - var18 + var16,
         var9 + var17 + var15,
         var10 + var18 + var16,
         var9 + var17 - var15,
         var10 + var18 - var16,
         var6
      );
   }

   private void quad(float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, int var9) {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      Matrix4f var10 = this.graphics.pose().last().pose();
      int var11 = var9 >>> 24 & 0xFF;
      int var12 = var9 >> 16 & 0xFF;
      int var13 = var9 >> 8 & 0xFF;
      int var14 = var9 & 0xFF;
      Tesselator var15 = Tesselator.getInstance();
      BufferBuilder var16 = var15.getBuilder();
      var16.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
      var16.vertex(var10, var1, var2, 0.0F).color(var12, var13, var14, var11).endVertex();
      var16.vertex(var10, var3, var4, 0.0F).color(var12, var13, var14, var11).endVertex();
      var16.vertex(var10, var5, var6, 0.0F).color(var12, var13, var14, var11).endVertex();
      var16.vertex(var10, var7, var8, 0.0F).color(var12, var13, var14, var11).endVertex();
      var15.end();
   }

   public void arc(float var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      var7 = withAlpha(var7, this.alpha);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      Matrix4f var8 = this.graphics.pose().last().pose();
      int var9 = var7 >>> 24 & 0xFF;
      int var10 = var7 >> 16 & 0xFF;
      int var11 = var7 >> 8 & 0xFF;
      int var12 = var7 & 0xFF;
      float var13 = this.originX + var1 * this.k;
      float var14 = this.originY + var2 * this.k;
      float var15 = var3 * this.k;
      float var16 = var4 * this.k;
      int var17 = Mth.clamp(Math.round((var6 - var5) / 2.0F), 2, 180);
      Tesselator var18 = Tesselator.getInstance();
      BufferBuilder var19 = var18.getBuilder();
      var19.begin(Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);

      for (int var20 = 0; var20 <= var17; var20++) {
         float var21 = (float)Math.toRadians(var5 + (var6 - var5) * var20 / var17);
         float var22 = Mth.sin(var21);
         float var23 = Mth.cos(var21);
         var19.vertex(var8, var13 + var16 * var22, var14 - var16 * var23, 0.0F).color(var10, var11, var12, var9).endVertex();
         var19.vertex(var8, var13 + var15 * var22, var14 - var15 * var23, 0.0F).color(var10, var11, var12, var9).endVertex();
      }

      var18.end();
   }

   public void ring(float var1, float var2, float var3, float var4, int var5) {
      var5 = withAlpha(var5, this.alpha);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      Matrix4f var6 = this.graphics.pose().last().pose();
      int var7 = var5 >>> 24 & 0xFF;
      int var8 = var5 >> 16 & 0xFF;
      int var9 = var5 >> 8 & 0xFF;
      int var10 = var5 & 0xFF;
      float var11 = this.originX + var1 * this.k;
      float var12 = this.originY + var2 * this.k;
      float var13 = var3 * this.k;
      float var14 = var4 * this.k;
      int var15 = Mth.clamp(Math.round(var14 / 2.0F), 24, 200);
      Tesselator var16 = Tesselator.getInstance();
      BufferBuilder var17 = var16.getBuilder();
      var17.begin(Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);

      for (int var18 = 0; var18 <= var15; var18++) {
         float var19 = (float)(var18 * 2.0 * Math.PI / var15);
         float var20 = Mth.cos(var19);
         float var21 = Mth.sin(var19);
         var17.vertex(var6, var11 + var14 * var20, var12 + var14 * var21, 0.0F).color(var8, var9, var10, var7).endVertex();
         var17.vertex(var6, var11 + var13 * var20, var12 + var13 * var21, 0.0F).color(var8, var9, var10, var7).endVertex();
      }

      var16.end();
   }

   public void texture(ResourceLocation var1, float var2, float var3, float var4, float var5, int var6) {
      this.texture(var1, var2, var3, var4, var5, var6, true);
   }

   public void texture(ResourceLocation var1, float var2, float var3, float var4, float var5, int var6, boolean var7) {
      this.texture(var1, var2, var3, var4, var5, 0.0F, 0.0F, 1.0F, 1.0F, var6, var7);
   }

   public void texture(
      ResourceLocation var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, int var10, boolean var11
   ) {
      int var12 = var11 ? 9729 : 9728;
      var10 = withAlpha(var10, this.alpha);
      float var13 = (var10 >>> 24 & 0xFF) / 255.0F;
      if (!(var13 <= 0.003F)) {
         float var14 = this.originX + var2 * this.k;
         float var15 = this.originY + var3 * this.k;
         float var16 = this.originX + (var2 + var4) * this.k;
         float var17 = this.originY + (var3 + var5) * this.k;
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.setShader(GameRenderer::getPositionTexShader);
         RenderSystem.setShaderTexture(0, var1);
         Minecraft.getInstance().getTextureManager().getTexture(var1).bind();
         RenderSystem.texParameter(3553, 10241, var12);
         RenderSystem.texParameter(3553, 10240, var12);
         RenderSystem.texParameter(3553, 10242, 33071);
         RenderSystem.texParameter(3553, 10243, 33071);
         RenderSystem.setShaderColor((var10 >> 16 & 0xFF) / 255.0F, (var10 >> 8 & 0xFF) / 255.0F, (var10 & 0xFF) / 255.0F, var13);
         Matrix4f var18 = this.graphics.pose().last().pose();
         Tesselator var19 = Tesselator.getInstance();
         BufferBuilder var20 = var19.getBuilder();
         var20.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
         var20.vertex(var18, var14, var17, 0.0F).uv(var6, var9).endVertex();
         var20.vertex(var18, var16, var17, 0.0F).uv(var8, var9).endVertex();
         var20.vertex(var18, var16, var15, 0.0F).uv(var8, var7).endVertex();
         var20.vertex(var18, var14, var15, 0.0F).uv(var6, var7).endVertex();
         var19.end();
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      }
   }

   public static double guiScaleFraction(double var0, double var2, double var4) {
      double var6 = Minecraft.getInstance().getWindow().getGuiScale();
      return Math.max(var4, Math.min(var0, var0 - var2 * (var6 - 1.0)));
   }

   public FLPVFont font(float var1) {
      return this.playerFont
         ? FLPVFont.getCase(Math.max(6, Math.round(var1 * this.k * this.textScale)))
         : FLPVFont.getNoAA(Math.max(6, Math.round(var1 * this.k * this.textScale)));
   }

   public float textWidth(String var1, float var2) {
      return this.font(var2).getWidth(var1) / this.k;
   }

   public void text(String var1, float var2, float var3, float var4, float var5, FLPVPixelCanvas.Align var6, float var7, int var8) {
      var8 = withAlpha(var8, this.alpha);
      if (var1 != null && !var1.isEmpty() && (var8 >>> 24 & 0xFF) >= 4) {
         FLPVFont var9 = this.font(var7);
         float var10 = var9.getWidth(var1);
         float var11 = this.originX + var2 * this.k;
         float var12 = this.originY + var3 * this.k;
         float var13 = var4 * this.k;
         float var14 = var5 * this.k;

         float var15 = switch (var6) {
            case LEFT -> var11;
            case CENTER -> var11 + (var13 - var10) / 2.0F;
            case RIGHT -> var11 + var13 - var10;
         };
         var9.draw(this.graphics.pose(), var1, var15, var9.getYForBox(var12, var14), var8);
      }
   }

   public void text(String var1, float var2, float var3, float var4, float var5, int var6) {
      this.text(var1, var2, var3, 1000.0F, var4, FLPVPixelCanvas.Align.LEFT, var5, var6);
   }

   public static int withAlpha(int var0, float var1) {
      int var2 = Mth.clamp(Math.round((var0 >>> 24 & 0xFF) * var1), 0, 255);
      return var2 << 24 | var0 & 16777215;
   }

   public static int mix(int var0, int var1, float var2) {
      var2 = Mth.clamp(var2, 0.0F, 1.0F);
      int var3 = Math.round(Mth.lerp(var2, var0 >>> 24 & 0xFF, var1 >>> 24 & 0xFF));
      int var4 = Math.round(Mth.lerp(var2, var0 >> 16 & 0xFF, var1 >> 16 & 0xFF));
      int var5 = Math.round(Mth.lerp(var2, var0 >> 8 & 0xFF, var1 >> 8 & 0xFF));
      int var6 = Math.round(Mth.lerp(var2, var0 & 0xFF, var1 & 0xFF));
      return var3 << 24 | var4 << 16 | var5 << 8 | var6;
   }

   public static enum Align {
      LEFT,
      CENTER,
      RIGHT;
   }
}
