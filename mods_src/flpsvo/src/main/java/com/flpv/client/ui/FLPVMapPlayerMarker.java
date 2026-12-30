package com.flpv.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

public final class FLPVMapPlayerMarker {
   private static final ResourceLocation ICON_COMMANDER = new ResourceLocation("flpv", "textures/gui/map/commander.png");
   private static final ResourceLocation ICON_PLAYER_ARROW = new ResourceLocation("flpv", "textures/gui/map/player_arrow.png");

   private FLPVMapPlayerMarker() {
   }

   public static float mapHeading(float var0) {
      return var0 + 180.0F;
   }

   public static void drawSelf(GuiGraphics var0, int var1, int var2, float var3, float var4) {
      PoseStack var5 = var0.pose();
      var5.pushPose();
      var5.translate(var1, var2, 0.0F);
      if (var4 != 1.0F) {
         var5.scale(var4, var4, 1.0F);
      }

      float var6 = mapHeading(var3);
      var5.mulPose(Axis.ZP.rotationDegrees(var6));
      drawFovCone(var5, 36.0F, 30.0F, -52429);
      byte var7 = 20;
      int var8 = var7 / 2;
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderColor(0.0F, 0.0F, 0.0F, 0.85F);
      var0.blit(ICON_PLAYER_ARROW, -var8 - 1, -var8 + 1, 0.0F, 0.0F, var7 + 2, var7 + 2, var7 + 2, var7 + 2);
      RenderSystem.setShaderColor(1.0F, 0.12F, 0.12F, 1.0F);
      var0.blit(ICON_PLAYER_ARROW, -var8, -var8, 0.0F, 0.0F, var7, var7, var7, var7);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      var5.popPose();
   }

   public static void draw(GuiGraphics var0, int var1, int var2, float var3, float var4) {
      drawSelf(var0, var1, var2, var3, var4);
   }

   public static void draw(GuiGraphics var0, int var1, int var2, float var3) {
      drawSelf(var0, var1, var2, var3, 1.0F);
   }

   public static void drawTeammate(
      GuiGraphics var0, int var1, int var2, float var3, boolean var4, boolean var5, boolean var6, int var7, boolean var8, float var9
   ) {
      PoseStack var10 = var0.pose();
      if (!var8 && !var6) {
         int var20 = var4 ? -13710223 : -13330213;
         var10.pushPose();
         var10.translate(var1, var2, 0.0F);
         if (var9 != 1.0F) {
            var10.scale(var9, var9, 1.0F);
         }

         float var21 = mapHeading(var3);
         var10.mulPose(Axis.ZP.rotationDegrees(var21));
         byte var22 = 4;
         var0.fill(-var22 - 1, -var22 - 1, var22 + 1, var22 + 1, -15724012);
         var0.fill(-var22, -var22, var22, var22, var20);
         var0.fill(-1, -var22 - 2, 1, -var22, -15724012);
         var0.fill(0, -var22 - 1, 1, -var22, var20);
         if (var5) {
            var10.pushPose();
            var10.mulPose(Axis.ZP.rotationDegrees(-var21));
            drawMedicCrossOnSquare(var0, 0, 0, 3);
            var10.popPose();
         }

         var10.popPose();
      } else {
         int var11 = Math.max(16, Math.round(22.0F * var9));
         int var12;
         int var13;
         if (var8) {
            var12 = -10496;
            var13 = -15724012;
         } else if (var4) {
            var12 = -13710223;
            var13 = -15724012;
         } else {
            var12 = -13330213;
            var13 = -1;
         }

         var10.pushPose();
         var10.translate(var1, var2, 0.0F);
         float var14 = mapHeading(var3);
         var10.mulPose(Axis.ZP.rotationDegrees(var14));
         float var15 = (var12 >> 16 & 0xFF) / 255.0F;
         float var16 = (var12 >> 8 & 0xFF) / 255.0F;
         float var17 = (var12 & 0xFF) / 255.0F;
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.setShaderColor(var15, var16, var17, 1.0F);
         var0.blit(ICON_COMMANDER, -var11 / 2, -var11 / 2, 0.0F, 0.0F, var11, var11, var11, var11);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         var10.pushPose();
         float var18 = var11 * 0.1F;
         var10.translate(0.0F, var18, 0.0F);
         var10.mulPose(Axis.ZP.rotationDegrees(-var14));
         if (var8) {
            float var19 = Math.max(3.0F, var11 * 0.18F);
            drawStar(var10, 0.0F, 0.0F, var19, var13);
         } else if (var7 > 0) {
            FLPVFont var23 = FLPVFont.get(Math.max(7.0F, (float)Math.round(10.0F * var9)));
            var23.drawCentered(var10, String.valueOf(var7), 0.0F, -var23.getLineHeight() / 2.0F + 0.5F, var13);
         }

         var10.popPose();
         var10.popPose();
      }
   }

   private static void drawMedicCrossOnSquare(GuiGraphics var0, int var1, int var2, int var3) {
      var0.fill(var1 - 1, var2 - var3, var1 + 2, var2 + var3 + 1, -1170910);
      var0.fill(var1 - var3, var2 - 1, var1 + var3 + 1, var2 + 2, -1170910);
   }

   private static void drawFovCone(PoseStack var0, float var1, float var2, int var3) {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      int var4 = var3 >> 16 & 0xFF;
      int var5 = var3 >> 8 & 0xFF;
      int var6 = var3 & 0xFF;
      byte var7 = 70;
      Matrix4f var8 = var0.last().pose();
      BufferBuilder var9 = Tesselator.getInstance().getBuilder();
      var9.begin(Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
      var9.vertex(var8, 0.0F, 0.0F, 0.0F).color(var4, var5, var6, var7).endVertex();
      byte var10 = 12;

      for (int var11 = 0; var11 <= var10; var11++) {
         float var12 = (float)var11 / var10;
         float var13 = -90.0F - var2 + var12 * (var2 * 2.0F);
         float var14 = (float)Math.toRadians(var13);
         float var15 = (float)Math.cos(var14) * var1;
         float var16 = (float)Math.sin(var14) * var1;
         var9.vertex(var8, var15, var16, 0.0F).color(var4, var5, var6, 0).endVertex();
      }

      BufferUploader.drawWithShader(var9.end());
      RenderSystem.disableBlend();
   }

   private static void fillTriangle(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      if ((var7 & 0xFF000000) != 0) {
         int var8 = Math.min(var1, Math.min(var3, var5));
         int var9 = Math.max(var1, Math.max(var3, var5));
         int var10 = Math.min(var2, Math.min(var4, var6));
         int var11 = Math.max(var2, Math.max(var4, var6));

         for (int var12 = var10; var12 <= var11; var12++) {
            int var13 = Integer.MAX_VALUE;
            int var14 = Integer.MIN_VALUE;
            if (intersects(var1, var2, var3, var4, var12)) {
               int var15 = interpolateX(var1, var2, var3, var4, var12);
               var13 = Math.min(var13, var15);
               var14 = Math.max(var14, var15);
            }

            if (intersects(var3, var4, var5, var6, var12)) {
               int var16 = interpolateX(var3, var4, var5, var6, var12);
               var13 = Math.min(var13, var16);
               var14 = Math.max(var14, var16);
            }

            if (intersects(var5, var6, var1, var2, var12)) {
               int var17 = interpolateX(var5, var6, var1, var2, var12);
               var13 = Math.min(var13, var17);
               var14 = Math.max(var14, var17);
            }

            if (var13 <= var14) {
               var0.fill(var13, var12, var14 + 1, var12 + 1, var7);
            }
         }
      }
   }

   private static boolean intersects(int var0, int var1, int var2, int var3, int var4) {
      return var4 >= Math.min(var1, var3) && var4 <= Math.max(var1, var3) && var1 != var3;
   }

   private static int interpolateX(int var0, int var1, int var2, int var3, int var4) {
      return var0 + (var4 - var1) * (var2 - var0) / (var3 - var1);
   }

   private static void drawFilledCircle(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      if ((var4 & 0xFF000000) != 0) {
         for (int var5 = -var3; var5 <= var3; var5++) {
            int var6 = (int)Math.round(Math.sqrt(var3 * var3 - var5 * var5));
            var0.fill(var1 - var6, var2 + var5, var1 + var6 + 1, var2 + var5 + 1, var4);
         }
      }
   }

   private static void drawCircleOutline(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      if (var3 > 0) {
         int var6 = Math.max(16, var3 * 4);

         for (int var7 = 0; var7 < var6; var7++) {
            double var8 = var7 * Math.PI * 2.0 / var6;
            double var10 = (var7 + 1) * Math.PI * 2.0 / var6;
            int var12 = var1 + (int)Math.round(Math.cos(var8) * var3);
            int var13 = var2 + (int)Math.round(Math.sin(var8) * var3);
            int var14 = var1 + (int)Math.round(Math.cos(var10) * var3);
            int var15 = var2 + (int)Math.round(Math.sin(var10) * var3);
            var0.fill(Math.min(var12, var14), Math.min(var13, var15), Math.max(var12, var14) + var5, Math.max(var13, var15) + var5, var4);
         }
      }
   }

   public static void drawStar(PoseStack var0, float var1, float var2, float var3, int var4) {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      int var5 = var4 >> 24 & 0xFF;
      int var6 = var4 >> 16 & 0xFF;
      int var7 = var4 >> 8 & 0xFF;
      int var8 = var4 & 0xFF;
      if (var5 == 0) {
         var5 = 255;
      }

      float var9 = var3 * 0.42F;
      Matrix4f var10 = var0.last().pose();
      BufferBuilder var11 = Tesselator.getInstance().getBuilder();
      var11.begin(Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
      var11.vertex(var10, var1, var2, 0.0F).color(var6, var7, var8, var5).endVertex();

      for (int var12 = 0; var12 <= 10; var12++) {
         float var13 = (float)((-Math.PI / 2) + var12 * Math.PI / 5.0);
         float var14 = var12 % 2 == 0 ? var3 : var9;
         float var15 = var1 + (float)Math.cos(var13) * var14;
         float var16 = var2 + (float)Math.sin(var13) * var14;
         var11.vertex(var10, var15, var16, 0.0F).color(var6, var7, var8, var5).endVertex();
      }

      BufferUploader.drawWithShader(var11.end());
   }
}
