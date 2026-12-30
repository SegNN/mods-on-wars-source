package com.flpv.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public final class FLPVSmoothHud {
   public static final int PANEL = -434432237;
   public static final int EDGE = -13423838;
   public static final int EDGE_LIGHT = -12963544;
   public static final int TRACK = -15856630;
   public static final int SAND = -2307672;
   public static final int TEXT = -1055018;
   public static final int MUTED = -6056318;
   public static final ResourceLocation ICON_HOURGLASS = new ResourceLocation("flpv", "textures/gui/hud/wipe_hourglass.png");
   public static final ResourceLocation ICON_PLANT = new ResourceLocation("flpv", "textures/gui/hud/zone_plant.png");
   public static final ResourceLocation ICON_MINE = new ResourceLocation("flpv", "textures/gui/hud/zone_mine.png");
   public static final ResourceLocation ICON_OIL = new ResourceLocation("flpv", "textures/gui/hud/zone_oil.png");
   public static final ResourceLocation ICON_INDUSTRY = new ResourceLocation("flpv", "textures/gui/hud/zone_industry.png");
   public static final ResourceLocation ICON_LUMBER = new ResourceLocation("flpv", "textures/gui/hud/zone_lumber.png");

   private FLPVSmoothHud() {
   }

   public static float scale(int var0, float var1, float var2) {
      return Math.max(var2, var0 / var1);
   }

   private static int fx(FLPVPixelCanvas var0, float var1) {
      return var0.originX + Math.round(var1 * var0.k);
   }

   private static int fy(FLPVPixelCanvas var0, float var1) {
      return var0.originY + Math.round(var1 * var0.k);
   }

   private static void fill(FLPVPixelCanvas var0, int var1, int var2, int var3, int var4, int var5) {
      if (var3 > var1 && var4 > var2) {
         var5 = FLPVPixelCanvas.withAlpha(var5, var0.alpha);
         if (var5 >>> 24 != 0) {
            var0.graphics().fill(var1, var2, var3, var4, var5);
         }
      }
   }

   private static void frame(FLPVPixelCanvas var0, int var1, int var2, int var3, int var4, int var5) {
      fill(var0, var1, var2, var3, var2 + 1, var5);
      fill(var0, var1, var4 - 1, var3, var4, var5);
      fill(var0, var1, var2 + 1, var1 + 1, var4 - 1, var5);
      fill(var0, var3 - 1, var2 + 1, var3, var4 - 1, var5);
   }

   public static void panel(FLPVPixelCanvas var0, float var1, float var2, float var3, float var4, int var5) {
      int var6 = fx(var0, var1);
      int var7 = fy(var0, var2);
      int var8 = fx(var0, var1 + var3);
      int var9 = fy(var0, var2 + var4);
      fill(var0, var6 + 1, var7 + 1, var8 - 1, var9 - 1, -434432237);
      frame(var0, var6, var7, var8, var9, -13423838);
      int var10 = Math.max(1, Math.round(var0.k * 0.6F));
      fill(var0, var6 + 1, var7 + 1, var8 - 1, var7 + 1 + var10, FLPVPixelCanvas.withAlpha(var5, 0.9F));
   }

   public static void iconTile(FLPVPixelCanvas var0, float var1, float var2, float var3, int var4, ResourceLocation var5) {
      int var6 = fx(var0, var1);
      int var7 = fy(var0, var2);
      int var8 = fx(var0, var1 + var3);
      int var9 = fy(var0, var2 + var3);
      fill(var0, var6 + 1, var7 + 1, var8 - 1, var9 - 1, FLPVPixelCanvas.mix(var4, -16777216, 0.66F));
      frame(var0, var6, var7, var8, var9, FLPVPixelCanvas.mix(var4, -16777216, 0.25F));
      float var10 = var3 * 0.17F;
      image(var0, var5, var1 + var10, var2 + var10, var3 - 2.0F * var10, var3 - 2.0F * var10, -791070);
   }

   public static void bar(FLPVPixelCanvas var0, float var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      int var8 = fx(var0, var1);
      int var9 = fy(var0, var2);
      int var10 = fx(var0, var1 + var3);
      int var11 = fy(var0, var2 + var4);
      fill(var0, var8 + 1, var9 + 1, var10 - 1, var11 - 1, -15856630);
      frame(var0, var8, var9, var10, var11, -12963544);
      int var12 = var8 + 1;
      int var13 = var9 + 1;
      int var14 = var10 - 1;
      int var15 = var11 - 1;
      int var16 = var14 - var12;
      if (var16 > 0 && var15 > var13) {
         float var17 = Math.max(0.0F, Math.min(1.0F, var5));
         float var18 = var16 * var17;
         int var19 = (int)var18;
         float var20 = var18 - var19;
         fill(var0, var12, var13, var12 + var19, var15, var6);
         if (var20 > 0.02F && var19 < var16) {
            fill(var0, var12 + var19, var13, var12 + var19 + 1, var15, FLPVPixelCanvas.withAlpha(var6, var20));
         }

         if (var19 > 0 && var15 - var13 > 2) {
            fill(var0, var12, var13, var12 + var19, var13 + 1, FLPVPixelCanvas.mix(var6, -1, 0.35F));
         }

         int var21 = Math.max(1, var7);
         int var22 = FLPVPixelCanvas.mix(var6, -16777216, 0.45F);

         for (int var23 = 1; var23 < var21; var23++) {
            int var24 = var12 + Math.round((float)(var16 * var23) / var21);
            fill(var0, var24, var13, var24 + 1, var15, var24 < var12 + var19 ? var22 : -13423838);
         }
      }
   }

   public static void image(FLPVPixelCanvas var0, ResourceLocation var1, float var2, float var3, float var4, float var5, int var6) {
      var6 = FLPVPixelCanvas.withAlpha(var6, var0.alpha);
      float var7 = (var6 >>> 24 & 0xFF) / 255.0F;
      if (!(var7 <= 0.003F)) {
         mipmaps(var1);
         float var8 = var0.originX + var2 * var0.k;
         float var9 = var0.originY + var3 * var0.k;
         float var10 = var0.originX + (var2 + var4) * var0.k;
         float var11 = var0.originY + (var3 + var5) * var0.k;
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.setShader(GameRenderer::getPositionTexShader);
         RenderSystem.setShaderTexture(0, var1);
         RenderSystem.setShaderColor((var6 >> 16 & 0xFF) / 255.0F, (var6 >> 8 & 0xFF) / 255.0F, (var6 & 0xFF) / 255.0F, var7);
         GuiGraphics var12 = var0.graphics();
         Matrix4f var13 = var12.pose().last().pose();
         BufferBuilder var14 = Tesselator.getInstance().getBuilder();
         var14.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
         var14.vertex(var13, var8, var11, 0.0F).uv(0.0F, 1.0F).endVertex();
         var14.vertex(var13, var10, var11, 0.0F).uv(1.0F, 1.0F).endVertex();
         var14.vertex(var13, var10, var9, 0.0F).uv(1.0F, 0.0F).endVertex();
         var14.vertex(var13, var8, var9, 0.0F).uv(0.0F, 0.0F).endVertex();
         Tesselator.getInstance().end();
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      }
   }

   public static void mipmaps(ResourceLocation var0) {
      RenderSystem.bindTexture(Minecraft.getInstance().getTextureManager().getTexture(var0).getId());
      short var1 = 3553;
      if (GL11.glGetTexParameteri(var1, 33085) != 4) {
         GL11.glTexParameteri(var1, 33085, 4);
         GL11.glTexParameteri(var1, 33083, 4);
         GL30.glGenerateMipmap(var1);
         GL11.glTexParameteri(var1, 10241, 9987);
         GL11.glTexParameteri(var1, 10240, 9729);
         GL11.glTexParameteri(var1, 10242, 33071);
         GL11.glTexParameteri(var1, 10243, 33071);
      }
   }
}
