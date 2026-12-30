package com.flpv.optics.client;

import com.flpv.optics.OpticKind;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

final class OpticOverlay {
   private static final int SEGMENTS = 288;
   private static final float[] RING = new float[]{0.74F, 0.88F, 0.96F};
   private static final float[] RING_ALPHA = new float[]{0.0F, 0.16F, 0.42F};

   private OpticOverlay() {
   }

   static void draw(GuiGraphics var0, OpticKind var1, float var2, float var3, double var4, String var6, float var7) {
      if (!(var2 <= 0.002F)) {
         Window var8 = Minecraft.getInstance().getWindow();
         int var9 = var8.getWidth();
         int var10 = var8.getHeight();
         double var11 = var8.getGuiScale();
         float var13 = var10 / 1080.0F;
         float var14 = var9 / 2.0F - 960.0F * var13;
         OpticReticle.Aperture var15 = var1 == OpticKind.RANGEFINDER ? OpticReticle.RANGEFINDER_APERTURE : OpticReticle.BINOCULARS_APERTURE;
         float var16 = var14 + var15.centerX() * var13;
         float var17 = var15.centerY() * var13;
         float var18 = var15.radius() * var13 * Math.max(1.0F, var3);
         Matrix4f var19 = var0.pose().last().pose();
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableDepthTest();
         RenderSystem.disableCull();
         RenderSystem.setShader(GameRenderer::getPositionColorShader);
         Tesselator var20 = Tesselator.getInstance();
         BufferBuilder var21 = var20.getBuilder();
         var21.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
         body(var21, var19, var11, var9, var10, var16, var17, var18, var2, var13);
         BufferUploader.drawWithShader(var21.end());
         OpticOverlay.Sheet var22 = new OpticOverlay.Sheet(var13, var14, var2, var7);
         if (var1 == OpticKind.RANGEFINDER) {
            OpticReticle.rangefinder(var22, var6);
         } else {
            OpticReticle.binoculars(var22, OpticReticle.unit(var4));
         }

         var21.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
         var22.flush(var21, var19, var11);
         BufferUploader.drawWithShader(var21.end());
         RenderSystem.enableCull();
         RenderSystem.enableDepthTest();
         RenderSystem.disableBlend();
      }
   }

   private static void body(BufferBuilder var0, Matrix4f var1, double var2, int var4, int var5, float var6, float var7, float var8, float var9, float var10) {
      float var11 = (float)Math.hypot(Math.max(var6, var4 - var6), Math.max(var7, var5 - var7)) + 8.0F;
      float var12 = Math.max(1.0F, var10 * 1.1F);
      float[] var13 = new float[]{var8 * RING[0], var8 * RING[1], var8 * RING[2], var8 - var12, var8 + 0.5F * var12, Math.max(var11, var8 + 4.0F)};
      float[] var14 = new float[]{RING_ALPHA[0], RING_ALPHA[1], RING_ALPHA[2], 0.55F, 1.0F, 1.0F};

      for (int var15 = 0; var15 + 1 < var13.length; var15++) {
         int var16 = Mth.clamp(Math.round(var14[var15] * var9 * 255.0F), 0, 255);
         int var17 = Mth.clamp(Math.round(var14[var15 + 1] * var9 * 255.0F), 0, 255);

         for (int var18 = 0; var18 < 288; var18++) {
            double var19 = (Math.PI * 2) * var18 / 288.0;
            double var21 = (Math.PI * 2) * (var18 + 1) / 288.0;
            float var23 = (float)Math.cos(var19);
            float var24 = (float)Math.sin(var19);
            float var25 = (float)Math.cos(var21);
            float var26 = (float)Math.sin(var21);
            vertex(var0, var1, var2, var6 + var23 * var13[var15], var7 + var24 * var13[var15], var16 << 24);
            vertex(var0, var1, var2, var6 + var25 * var13[var15], var7 + var26 * var13[var15], var16 << 24);
            vertex(var0, var1, var2, var6 + var25 * var13[var15 + 1], var7 + var26 * var13[var15 + 1], var17 << 24);
            vertex(var0, var1, var2, var6 + var23 * var13[var15 + 1], var7 + var24 * var13[var15 + 1], var17 << 24);
         }
      }
   }

   private static void vertex(BufferBuilder var0, Matrix4f var1, double var2, float var4, float var5, int var6) {
      var0.vertex(var1, (float)(var4 / var2), (float)(var5 / var2), 0.0F).color(var6 >> 16 & 0xFF, var6 >> 8 & 0xFF, var6 & 0xFF, var6 >>> 24).endVertex();
   }

   private static final class Sheet implements OpticReticle.Canvas {
      private final float scale;
      private final float offsetX;
      private final float visibility;
      private final float pulse;
      private final List<OpticOverlay.Sheet.Box> boxes = new ArrayList<>();

      Sheet(float var1, float var2, float var3, float var4) {
         this.scale = var1;
         this.offsetX = var2;
         this.visibility = var3;
         this.pulse = var4;
      }

      @Override
      public void rect(float var1, float var2, float var3, float var4, int var5) {
         int var6 = Math.round(this.offsetX + var1 * this.scale);
         int var7 = Math.round(var2 * this.scale);
         int var8 = Math.round(this.offsetX + var3 * this.scale);
         int var9 = Math.round(var4 * this.scale);
         if (var8 <= var6) {
            var8 = var6 + 1;
         }

         if (var9 <= var7) {
            var9 = var7 + 1;
         }

         this.boxes.add(new OpticOverlay.Sheet.Box(var6, var7, var8, var9, var5));
      }

      @Override
      public void text(String var1, float var2, float var3, float var4, int var5) {
         int var6 = Math.max(1, Math.round(var4 * this.scale));
         int var7 = Math.round(this.offsetX + var2 * this.scale);
         int var8 = Math.round(var3 * this.scale);

         for (PixelFont.Run var10 : PixelFont.runs(var1)) {
            int var11 = var7 + var10.column() * var6;
            int var12 = var8 + var10.row() * var6;
            this.boxes.add(new OpticOverlay.Sheet.Box(var11, var12, var11 + var10.length() * var6, var12 + var6, var5));
         }
      }

      void flush(BufferBuilder var1, Matrix4f var2, double var3) {
         int var5 = Math.round(this.visibility * 255.0F);
         int var6 = Math.round(this.pulse * 1.5F);

         for (OpticOverlay.Sheet.Box var8 : this.boxes) {
            int var9 = var8.color() == -65536 ? var6 : 0;
            quad(var1, var2, var3, var8.x0() - var9, var8.y0() - var9, var8.x1() + var9, var8.y1() + var9, var5 << 24 | var8.color() & 16777215);
         }
      }

      private static void quad(BufferBuilder var0, Matrix4f var1, double var2, int var4, int var5, int var6, int var7, int var8) {
         OpticOverlay.vertex(var0, var1, var2, (float)var4, (float)var5, var8);
         OpticOverlay.vertex(var0, var1, var2, (float)var4, (float)var7, var8);
         OpticOverlay.vertex(var0, var1, var2, (float)var6, (float)var7, var8);
         OpticOverlay.vertex(var0, var1, var2, (float)var6, (float)var5, var8);
      }

      private record Box(int x0, int y0, int x1, int y1, int color) {
      }
   }
}
