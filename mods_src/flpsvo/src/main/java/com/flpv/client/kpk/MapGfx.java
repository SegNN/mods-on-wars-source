package com.flpv.client.kpk;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

final class MapGfx {
   static final int LEFT = 0;
   static final int CENTER = 1;
   static final int RIGHT = 2;
   private final Matrix4f matrix;

   MapGfx(Matrix4f var1) {
      this.matrix = var1;
   }

   private static int a(int var0) {
      return var0 >>> 24;
   }

   private static int r(int var0) {
      return var0 >> 16 & 0xFF;
   }

   private static int g(int var0) {
      return var0 >> 8 & 0xFF;
   }

   private static int b(int var0) {
      return var0 & 0xFF;
   }

   static int alpha(int var0, float var1) {
      return Math.max(0, Math.min(255, Math.round(a(var0) * var1))) << 24 | var0 & 16777215;
   }

   private BufferBuilder colored(Mode var1) {
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      BufferBuilder var2 = Tesselator.getInstance().getBuilder();
      var2.begin(var1, DefaultVertexFormat.POSITION_COLOR);
      return var2;
   }

   private void vertex(BufferBuilder var1, float var2, float var3, int var4) {
      var1.vertex(this.matrix, var2, var3, 0.0F).color(r(var4), g(var4), b(var4), a(var4)).endVertex();
   }

   void rect(float var1, float var2, float var3, float var4, int var5) {
      this.gradient(var1, var2, var3, var4, var5, var5, var5, var5);
   }

   void gradient(float var1, float var2, float var3, float var4, int var5, int var6, int var7, int var8) {
      BufferBuilder var9 = this.colored(Mode.QUADS);
      this.vertex(var9, var1, var4, var8);
      this.vertex(var9, var3, var4, var7);
      this.vertex(var9, var3, var2, var6);
      this.vertex(var9, var1, var2, var5);
      BufferUploader.drawWithShader(var9.end());
   }

   void frame(float var1, float var2, float var3, float var4, float var5, int var6) {
      this.rect(var1, var2, var3, var2 + var5, var6);
      this.rect(var1, var4 - var5, var3, var4, var6);
      this.rect(var1, var2 + var5, var1 + var5, var4 - var5, var6);
      this.rect(var3 - var5, var2 + var5, var3, var4 - var5, var6);
   }

   void lines(float[] var1, int var2, float var3, int var4) {
      if (var2 > 0) {
         BufferBuilder var5 = this.colored(Mode.QUADS);

         for (byte var6 = 0; var6 < var2 * 4; var6 += 4) {
            float var7 = var1[var6 + 2] - var1[var6];
            float var8 = var1[var6 + 3] - var1[var6 + 1];
            float var9 = (float)Math.sqrt(var7 * var7 + var8 * var8);
            if (!(var9 < 1.0E-4F)) {
               float var10 = -var8 / var9 * var3 / 2.0F;
               float var11 = var7 / var9 * var3 / 2.0F;
               this.vertex(var5, var1[var6] + var10, var1[var6 + 1] + var11, var4);
               this.vertex(var5, var1[var6 + 2] + var10, var1[var6 + 3] + var11, var4);
               this.vertex(var5, var1[var6 + 2] - var10, var1[var6 + 3] - var11, var4);
               this.vertex(var5, var1[var6] - var10, var1[var6 + 1] - var11, var4);
            }
         }

         BufferUploader.drawWithShader(var5.end());
      }
   }

   void line(float var1, float var2, float var3, float var4, float var5, int var6) {
      float var7 = var3 - var1;
      float var8 = var4 - var2;
      float var9 = (float)Math.sqrt(var7 * var7 + var8 * var8);
      if (!(var9 < 1.0E-4F)) {
         float var10 = -var8 / var9 * var5 / 2.0F;
         float var11 = var7 / var9 * var5 / 2.0F;
         BufferBuilder var12 = this.colored(Mode.QUADS);
         this.vertex(var12, var1 + var10, var2 + var11, var6);
         this.vertex(var12, var3 + var10, var4 + var11, var6);
         this.vertex(var12, var3 - var10, var4 - var11, var6);
         this.vertex(var12, var1 - var10, var2 - var11, var6);
         BufferUploader.drawWithShader(var12.end());
      }
   }

   private static int segments(float var0) {
      return Math.max(24, Math.min(180, (int)(var0 * 0.7F)));
   }

   void circle(float var1, float var2, float var3, int var4) {
      BufferBuilder var5 = this.colored(Mode.TRIANGLE_FAN);
      this.vertex(var5, var1, var2, var4);
      int var6 = segments(var3);

      for (int var7 = 0; var7 <= var6; var7++) {
         double var8 = (Math.PI * 2) * var7 / var6;
         this.vertex(var5, var1 + (float)Math.cos(var8) * var3, var2 + (float)Math.sin(var8) * var3, var4);
      }

      BufferUploader.drawWithShader(var5.end());
   }

   void ring(float var1, float var2, float var3, float var4, int var5) {
      BufferBuilder var6 = this.colored(Mode.TRIANGLE_STRIP);
      int var7 = segments(var3);
      float var8 = Math.max(0.0F, var3 - var4);

      for (int var9 = 0; var9 <= var7; var9++) {
         double var10 = (Math.PI * 2) * var9 / var7;
         float var12 = (float)Math.cos(var10);
         float var13 = (float)Math.sin(var10);
         this.vertex(var6, var1 + var12 * var3, var2 + var13 * var3, var5);
         this.vertex(var6, var1 + var12 * var8, var2 + var13 * var8, var5);
      }

      BufferUploader.drawWithShader(var6.end());
   }

   void arc(float var1, float var2, float var3, float var4, float var5, float var6, float var7, int var8) {
      if (!(var4 - var3 < 1.0F) && var8 >>> 24 != 0) {
         boolean var9 = var6 - var5 >= 359.9F;
         double var10 = Math.toRadians(var5 - 90.0F);
         double var12 = Math.toRadians(var6 - 90.0F);
         int var14 = Math.max(3, Math.min(200, (int)Math.ceil((var12 - var10) * var4 / 5.0)));
         int var15 = var8 & 16777215;
         float[] var16 = new float[]{var3 - 0.5F, var3 + 0.5F, var4 - 0.5F, var4 + 0.5F};
         int[] var17 = new int[]{var15, var8, var8, var15};
         BufferBuilder var18 = this.colored(Mode.QUADS);

         for (int var19 = 0; var19 < 3; var19++) {
            double var20 = var9 ? 0.0 : Math.asin(Math.min(1.0F, var7 / 2.0F / Math.max(1.0F, var16[var19])));
            double var22 = var9 ? 0.0 : Math.asin(Math.min(1.0F, var7 / 2.0F / var16[var19 + 1]));

            for (int var24 = 0; var24 < var14; var24++) {
               double var25 = (double)var24 / var14;
               double var27 = (double)(var24 + 1) / var14;
               double var29 = var10 + var20 + (var12 - var10 - 2.0 * var20) * var25;
               double var31 = var10 + var20 + (var12 - var10 - 2.0 * var20) * var27;
               double var33 = var10 + var22 + (var12 - var10 - 2.0 * var22) * var25;
               double var35 = var10 + var22 + (var12 - var10 - 2.0 * var22) * var27;
               this.vertex(var18, var1 + (float)Math.cos(var29) * var16[var19], var2 + (float)Math.sin(var29) * var16[var19], var17[var19]);
               this.vertex(var18, var1 + (float)Math.cos(var33) * var16[var19 + 1], var2 + (float)Math.sin(var33) * var16[var19 + 1], var17[var19 + 1]);
               this.vertex(var18, var1 + (float)Math.cos(var35) * var16[var19 + 1], var2 + (float)Math.sin(var35) * var16[var19 + 1], var17[var19 + 1]);
               this.vertex(var18, var1 + (float)Math.cos(var31) * var16[var19], var2 + (float)Math.sin(var31) * var16[var19], var17[var19]);
            }
         }

         if (!var9) {
            for (int var37 = 0; var37 < 2; var37++) {
               int var38 = var37 == 0 ? 1 : -1;
               double var21 = var37 == 0 ? var10 : var12;
               double var23 = var21 + var38 * Math.asin(Math.min(1.0F, var7 / 2.0F / Math.max(1.0F, var3)));
               double var39 = var21 + var38 * Math.asin(Math.min(1.0F, var7 / 2.0F / var4));
               float var40 = var1 + (float)Math.cos(var23) * var3;
               float var28 = var2 + (float)Math.sin(var23) * var3;
               float var41 = var1 + (float)Math.cos(var39) * var4;
               float var30 = var2 + (float)Math.sin(var39) * var4;
               float var42 = (float)Math.sin(var21) * var38;
               float var32 = (float)(-Math.cos(var21)) * var38;
               this.vertex(var18, var40, var28, var8);
               this.vertex(var18, var41, var30, var8);
               this.vertex(var18, var41 + var42, var30 + var32, var15);
               this.vertex(var18, var40 + var42, var28 + var32, var15);
            }
         }

         BufferUploader.drawWithShader(var18.end());
      }
   }

   void dashedRing(float var1, float var2, float var3, float var4, int var5, float var6, int var7) {
      float var8 = Math.max(0.0F, var3 - var4);
      BufferBuilder var9 = this.colored(Mode.QUADS);
      int var10 = Math.max(2, (int)Math.ceil(var3 / 14.0F));

      for (int var11 = 0; var11 < var5; var11++) {
         double var12 = (Math.PI * 2) * var11 / var5;
         double var14 = (Math.PI * 2) / var5 * var6;

         for (int var16 = 0; var16 < var10; var16++) {
            double var17 = var12 + var14 * var16 / var10;
            double var19 = var12 + var14 * (var16 + 1) / var10;
            float var21 = (float)Math.cos(var17);
            float var22 = (float)Math.sin(var17);
            float var23 = (float)Math.cos(var19);
            float var24 = (float)Math.sin(var19);
            this.vertex(var9, var1 + var21 * var8, var2 + var22 * var8, var7);
            this.vertex(var9, var1 + var21 * var3, var2 + var22 * var3, var7);
            this.vertex(var9, var1 + var23 * var3, var2 + var24 * var3, var7);
            this.vertex(var9, var1 + var23 * var8, var2 + var24 * var8, var7);
         }
      }

      BufferUploader.drawWithShader(var9.end());
   }

   void sector(float var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      BufferBuilder var8 = this.colored(Mode.TRIANGLE_FAN);
      this.vertex(var8, var1, var2, var6);
      byte var9 = 28;

      for (int var10 = 0; var10 <= var9; var10++) {
         double var11 = Math.toRadians(var4 - 90.0F - var5 + 2.0F * var5 * var10 / var9);
         this.vertex(var8, var1 + (float)Math.cos(var11) * var3, var2 + (float)Math.sin(var11) * var3, var7);
      }

      BufferUploader.drawWithShader(var8.end());
   }

   void wedge(float var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      float var8 = var5 - var4;
      if (!(var8 <= 0.0F) && !(var3 <= 0.0F)) {
         int var9 = Math.max(1, (int)Math.ceil(var8 / Math.max(1.0F, Math.min(6.0F, 300.0F / Math.max(20.0F, var3)))));
         BufferBuilder var10 = this.colored(Mode.TRIANGLE_FAN);
         this.vertex(var10, var1, var2, var6);

         for (int var11 = 0; var11 <= var9; var11++) {
            double var12 = Math.toRadians(var4 - 90.0F + var8 * var11 / var9);
            this.vertex(var10, var1 + (float)Math.cos(var12) * var3, var2 + (float)Math.sin(var12) * var3, var7);
         }

         BufferUploader.drawWithShader(var10.end());
      }
   }

   void triangle(float var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      BufferBuilder var8 = this.colored(Mode.TRIANGLES);
      this.vertex(var8, var1, var2, var7);
      this.vertex(var8, var3, var4, var7);
      this.vertex(var8, var5, var6, var7);
      BufferUploader.drawWithShader(var8.end());
   }

   void texture(ResourceLocation var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, int var10) {
      RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
      RenderSystem.setShaderTexture(0, var1);
      BufferBuilder var11 = Tesselator.getInstance().getBuilder();
      var11.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      textured(var11, this.matrix, var2, var5, var6, var9, var10);
      textured(var11, this.matrix, var4, var5, var8, var9, var10);
      textured(var11, this.matrix, var4, var3, var8, var7, var10);
      textured(var11, this.matrix, var2, var3, var6, var7, var10);
      BufferUploader.drawWithShader(var11.end());
   }

   static void mipmaps(ResourceLocation var0) {
      RenderSystem.bindTexture(Minecraft.getInstance().getTextureManager().getTexture(var0).getId());
      short var1 = 3553;
      if (GL11.glGetTexParameteri(var1, 33085) != 4) {
         GL11.glTexParameteri(var1, 33085, 4);
         GL11.glTexParameteri(var1, 33083, 4);
         GL30.glGenerateMipmap(var1);
         GL11.glTexParameteri(var1, 10241, 9987);
         GL11.glTexParameteri(var1, 10240, 9729);
      }
   }

   void textureId(int var1, float var2, float var3, float var4, float var5, int var6) {
      RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
      RenderSystem.setShaderTexture(0, var1);
      BufferBuilder var7 = Tesselator.getInstance().getBuilder();
      var7.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      textured(var7, this.matrix, var2, var5, 0.0F, 0.0F, var6);
      textured(var7, this.matrix, var4, var5, 1.0F, 0.0F, var6);
      textured(var7, this.matrix, var4, var3, 1.0F, 1.0F, var6);
      textured(var7, this.matrix, var2, var3, 0.0F, 1.0F, var6);
      BufferUploader.drawWithShader(var7.end());
   }

   void textureIdUv(int var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, int var10) {
      RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
      RenderSystem.setShaderTexture(0, var1);
      BufferBuilder var11 = Tesselator.getInstance().getBuilder();
      var11.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      textured(var11, this.matrix, var2, var5, var6, 1.0F - var9, var10);
      textured(var11, this.matrix, var4, var5, var8, 1.0F - var9, var10);
      textured(var11, this.matrix, var4, var3, var8, 1.0F - var7, var10);
      textured(var11, this.matrix, var2, var3, var6, 1.0F - var7, var10);
      BufferUploader.drawWithShader(var11.end());
   }

   void icon(ResourceLocation var1, float var2, float var3, float var4, float var5, int var6) {
      Matrix4f var7 = new Matrix4f(this.matrix).translate(var2, var3, 0.0F).rotateZ((float)Math.toRadians(var5));
      RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
      RenderSystem.setShaderTexture(0, var1);
      BufferBuilder var8 = Tesselator.getInstance().getBuilder();
      var8.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      float var9 = var4 / 2.0F;
      textured(var8, var7, -var9, var9, 0.0F, 1.0F, var6);
      textured(var8, var7, var9, var9, 1.0F, 1.0F, var6);
      textured(var8, var7, var9, -var9, 1.0F, 0.0F, var6);
      textured(var8, var7, -var9, -var9, 0.0F, 0.0F, var6);
      BufferUploader.drawWithShader(var8.end());
   }

   void stamps(ResourceLocation var1, float[] var2, int var3, float var4, int var5) {
      if (var3 > 0) {
         RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
         RenderSystem.setShaderTexture(0, var1);
         BufferBuilder var6 = Tesselator.getInstance().getBuilder();
         var6.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
         float var7 = var4 / 2.0F;

         for (int var8 = 0; var8 < var3; var8++) {
            float var9 = var2[var8 * 2];
            float var10 = var2[var8 * 2 + 1];
            textured(var6, this.matrix, var9 - var7, var10 + var7, 0.0F, 1.0F, var5);
            textured(var6, this.matrix, var9 + var7, var10 + var7, 1.0F, 1.0F, var5);
            textured(var6, this.matrix, var9 + var7, var10 - var7, 1.0F, 0.0F, var5);
            textured(var6, this.matrix, var9 - var7, var10 - var7, 0.0F, 0.0F, var5);
         }

         BufferUploader.drawWithShader(var6.end());
      }
   }

   void sheetIcon(int var1, float var2, float var3, float var4, int var5) {
      RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
      RenderSystem.setShaderTexture(0, MapIcons.SHEET);
      BufferBuilder var6 = Tesselator.getInstance().getBuilder();
      var6.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      MapIcons.put(var6, this.matrix, var1, var2, var3, var4, 1.0F, var5);
      BufferUploader.drawWithShader(var6.end());
   }

   private static void textured(BufferBuilder var0, Matrix4f var1, float var2, float var3, float var4, float var5, int var6) {
      var0.vertex(var1, var2, var3, 0.0F).uv(var4, var5).color(r(var6), g(var6), b(var6), a(var6)).endVertex();
   }

   void text(String var1, float var2, float var3, int var4, int var5, int var6) {
      this.text(var1, var2, var3, var4, var5, var6, true);
   }

   void text(String var1, float var2, float var3, int var4, int var5, int var6, boolean var7) {
      this.text(var1, var2, var3, var4, var5, var6, var7, false);
   }

   void text(String var1, float var2, float var3, int var4, int var5, int var6, boolean var7, boolean var8) {
      if (!var1.isEmpty()) {
         TabletText.Entry var9 = TabletText.get(var1, var4, var7, var8);
         float var10 = var6 == 1 ? var2 - var9.advance() / 2.0F : (var6 == 2 ? var2 - var9.advance() : var2);
         var10 = Math.round(var10) - 2;
         float var11 = Math.round(var3) - var9.top();
         this.texture(var9.texture(), var10, var11, var10 + var9.width(), var11 + var9.height(), 0.0F, 0.0F, 1.0F, 1.0F, var5);
      }
   }

   private void quad(BufferBuilder var1, float var2, float var3, float var4, float var5, int var6) {
      this.vertex(var1, var2, var5, var6);
      this.vertex(var1, var4, var5, var6);
      this.vertex(var1, var4, var3, var6);
      this.vertex(var1, var2, var3, var6);
   }

   void pixelRect(float var1, float var2, float var3, float var4, float var5, int var6, boolean var7, boolean var8, int var9) {
      var1 = Math.round(var1);
      var2 = Math.round(var2);
      var3 = Math.round(var3);
      var4 = Math.round(var4);
      var6 = Math.max(0, Math.min(var6, (int)((Math.min(var3 - var1, var4 - var2) / var5 - 1.0F) / 2.0F)));
      BufferBuilder var10 = this.colored(Mode.QUADS);

      for (int var11 = 0; var11 < var6; var11++) {
         float var12 = (var6 - var11) * var5;
         float var13 = var7 ? var1 + var12 : var1;
         float var14 = var8 ? var3 - var12 : var3;
         this.quad(var10, var13, var2 + var11 * var5, var14, var2 + (var11 + 1) * var5, var9);
         this.quad(var10, var13, var4 - (var11 + 1) * var5, var14, var4 - var11 * var5, var9);
      }

      this.quad(var10, var1, var2 + var6 * var5, var3, var4 - var6 * var5, var9);
      BufferUploader.drawWithShader(var10.end());
   }

   private void stretch(BufferBuilder var1, float var2, float var3, float var4, float var5, float var6, boolean var7, int var8) {
      if (!(var4 <= var2) && !(var5 <= var3)) {
         if (!var7) {
            this.quad(var1, var2, var3, var4, var5, var8);
         } else {
            boolean var9 = var4 - var2 >= var5 - var3;
            float var10 = 6.0F * var6;
            float var11 = 4.0F * var6;
            float var12 = var9 ? var2 : var3;
            float var13 = var9 ? var4 : var5;

            for (float var14 = var12; var14 < var13; var14 += var10 + var11) {
               float var15 = Math.min(var13, var14 + var10);
               if (var9) {
                  this.quad(var1, var14, var3, var15, var5, var8);
               } else {
                  this.quad(var1, var2, var14, var4, var15, var8);
               }
            }
         }
      }
   }

   void pixelFrame(float var1, float var2, float var3, float var4, float var5, int var6, boolean var7, int var8) {
      var1 = Math.round(var1);
      var2 = Math.round(var2);
      var3 = Math.round(var3);
      var4 = Math.round(var4);
      var6 = Math.max(1, Math.min(var6, (int)((Math.min(var3 - var1, var4 - var2) / var5 - 1.0F) / 2.0F)));
      BufferBuilder var9 = this.colored(Mode.QUADS);
      float var10 = var1 + var6 * var5;
      float var11 = var3 - var6 * var5;
      float var12 = var2 + var6 * var5;
      float var13 = var4 - var6 * var5;
      this.stretch(var9, var10, var2, var11, var2 + var5, var5, var7, var8);
      this.stretch(var9, var10, var4 - var5, var11, var4, var5, var7, var8);
      this.stretch(var9, var1, var12, var1 + var5, var13, var5, var7, var8);
      this.stretch(var9, var3 - var5, var12, var3, var13, var5, var7, var8);

      for (int var14 = 1; var14 < var6; var14++) {
         float var15 = var1 + (var6 - var14) * var5;
         float var16 = var3 - (var6 - var14 + 1) * var5;
         float var17 = var2 + var14 * var5;
         float var18 = var4 - (var14 + 1) * var5;
         this.quad(var9, var15, var17, var15 + var5, var17 + var5, var8);
         this.quad(var9, var16, var17, var16 + var5, var17 + var5, var8);
         this.quad(var9, var15, var18, var15 + var5, var18 + var5, var8);
         this.quad(var9, var16, var18, var16 + var5, var18 + var5, var8);
      }

      BufferUploader.drawWithShader(var9.end());
   }

   void pixelRect(float var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      this.pixelRect(var1, var2, var3, var4, var5, var6, true, true, var7);
   }

   void plate(float var1, float var2, float var3, float var4, float var5, int var6, MapStyle.Style var7, boolean var8) {
      this.plate(var1, var2, var3, var4, var5, var6, var7.edge(), var7.fill(), var7.highlight(), var7.shade(), var8);
   }

   void plate(float var1, float var2, float var3, float var4, float var5, int var6, int var7, int var8, int var9, int var10, boolean var11) {
      if (var11) {
         this.pixelRect(var1, var2 + 2.0F * var5, var3, var4 + 2.0F * var5, var5, var6, 1711276032);
      }

      this.pixelRect(var1, var2, var3, var4, var5, var6, var7);
      this.pixelRect(var1 + var5, var2 + var5, var3 - var5, var4 - var5, var5, Math.max(0, var6 - 1), var8);
      float var12 = var6 * var5;
      if (var3 - var1 > var12 * 2.0F + var5 && var4 - var2 > var5 * 4.0F) {
         this.rect(Math.round(var1 + var12), Math.round(var2 + var5), Math.round(var3 - var12), Math.round(var2 + 2.0F * var5), var9);
         this.rect(Math.round(var1 + var12), Math.round(var4 - 2.0F * var5), Math.round(var3 - var12), Math.round(var4 - var5), var10);
      }
   }

   void card(float var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      var1 = Math.round(var1);
      var2 = Math.round(var2);
      var3 = Math.round(var3);
      var4 = Math.round(var4);
      this.rect(var1 + var5, var2 + var5, var3 - var5, var4 - var5, var7);
      this.frame(var1, var2, var3, var4, var5, var6);
   }

   void word(String var1, float var2, float var3, int var4, int var5, int var6) {
      float[] var7 = TabletText.cap(var4);
      this.text(var1, var2, var3 - var7[0] - var7[1] / 2.0F, var4, var5, var6, false);
   }

   void caption(String var1, float var2, float var3, int var4, int var5, int var6) {
      if (!var1.isEmpty() && a(var5) != 0) {
         TabletText.Entry var7 = TabletText.get(var1, var4, false);
         float var8 = Math.round(var6 == 1 ? var2 - var7.advance() / 2.0F : (var6 == 2 ? var2 - var7.advance() : var2)) - 2;
         float var9 = Math.round(var3 - TabletText.cap(var4)[0]) - var7.top();
         int var10 = Math.max(1, Math.round(var4 / 13.0F));
         int var11 = a(var5) * a(var5) / 255 << 24 | 986379;
         RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
         RenderSystem.setShaderTexture(0, var7.texture());
         BufferBuilder var12 = Tesselator.getInstance().getBuilder();
         var12.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

         for (int var13 = -var10; var13 <= var10; var13 += var10) {
            for (int var14 = -var10; var14 <= var10; var14 += var10) {
               if (var14 != 0 || var13 != 0) {
                  this.letters(var12, var7, var8 + var14, var9 + var13, var11);
               }
            }
         }

         this.letters(var12, var7, var8, var9, var5);
         BufferUploader.drawWithShader(var12.end());
      }
   }

   private void letters(BufferBuilder var1, TabletText.Entry var2, float var3, float var4, int var5) {
      float var6 = var3 + var2.width();
      float var7 = var4 + var2.height();
      textured(var1, this.matrix, var3, var7, 0.0F, 1.0F, var5);
      textured(var1, this.matrix, var6, var7, 1.0F, 1.0F, var5);
      textured(var1, this.matrix, var6, var4, 1.0F, 0.0F, var5);
      textured(var1, this.matrix, var3, var4, 0.0F, 0.0F, var5);
   }

   void rects(float[] var1, int var2, int var3) {
      if (var2 > 0) {
         BufferBuilder var4 = this.colored(Mode.QUADS);

         for (byte var5 = 0; var5 < var2 * 4; var5 += 4) {
            this.quad(var4, var1[var5], var1[var5 + 1], var1[var5 + 2], var1[var5 + 3], var3);
         }

         BufferUploader.drawWithShader(var4.end());
      }
   }
}
