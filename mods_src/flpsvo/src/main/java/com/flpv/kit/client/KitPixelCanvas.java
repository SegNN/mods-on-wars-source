package com.flpv.kit.client;

import com.flpv.client.ui.FLPVFont;
import com.flpv.client.ui.UiFont;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

public final class KitPixelCanvas {
   private static final double FIT = 0.97;
   private final GuiGraphics graphics;
   public final double guiScale;
   public final float k;
   public final int originX;
   public final int originY;
   public final int designW;
   public final int designH;
   public final int fbW;
   public final int fbH;
   public float alpha = 1.0F;
   private static final Map<Integer, float[]> CAPS = new ConcurrentHashMap<>();
   private static volatile Font ten;

   private KitPixelCanvas(GuiGraphics var1, int var2, int var3) {
      Window var4 = Minecraft.getInstance().getWindow();
      this.graphics = var1;
      this.guiScale = var4.getGuiScale();
      this.fbW = var4.getWidth();
      this.fbH = var4.getHeight();
      this.designW = var2;
      this.designH = var3;
      double var5 = Math.min(this.fbW * 0.97 / var2, this.fbH * 0.97 / var3);
      this.k = (float)Math.max(1.0, Math.floor(var5 * 2.0) / 2.0);
      this.originX = Math.round((this.fbW - var2 * this.k) / 2.0F);
      this.originY = Math.round((this.fbH - var3 * this.k) / 2.0F);
   }

   public static KitPixelCanvas ofFit(GuiGraphics var0, int var1, int var2) {
      return new KitPixelCanvas(var0, var1, var2);
   }

   public static KitPixelCanvas forInputFit(int var0, int var1) {
      return new KitPixelCanvas(null, var0, var1);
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

   public float guiX(float var1) {
      return (float)((this.originX + var1 * this.k) / this.guiScale);
   }

   public float guiY(float var1) {
      return (float)((this.originY + var1 * this.k) / this.guiScale);
   }

   public float guiLen(float var1) {
      return (float)(var1 * this.k / this.guiScale);
   }

   private int px(float var1) {
      return this.originX + Math.round(var1 * this.k);
   }

   private int py(float var1) {
      return this.originY + Math.round(var1 * this.k);
   }

   public void rect(float var1, float var2, float var3, float var4, int var5) {
      var5 = withAlpha(var5, this.alpha);
      if (var5 >>> 24 != 0) {
         this.graphics.fill(this.px(var1), this.py(var2), this.px(var1 + var3), this.py(var2 + var4), var5);
      }
   }

   public int thin() {
      return Math.max(1, Math.round(this.k / 2.5F));
   }

   public void outlineThin(float var1, float var2, float var3, float var4, int var5) {
      var5 = withAlpha(var5, this.alpha);
      if (var5 >>> 24 != 0) {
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
      if (var4 >>> 24 != 0) {
         int var5 = this.py(var2);
         this.graphics.fill(this.px(var1), var5, this.px(var1 + var3), var5 + this.thin(), var4);
      }
   }

   public void vLine(float var1, float var2, float var3, int var4) {
      var4 = withAlpha(var4, this.alpha);
      if (var4 >>> 24 != 0) {
         int var5 = this.px(var1);
         this.graphics.fill(var5, this.py(var2), var5 + this.thin(), this.py(var2 + var3), var4);
      }
   }

   public void brackets(float var1, float var2, float var3, float var4, float var5, int var6) {
      var6 = withAlpha(var6, this.alpha);
      if (var6 >>> 24 != 0) {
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

   public FLPVFont font(float var1) {
      return FLPVFont.getNoAA(this.fontPx(var1));
   }

   private int fontPx(float var1) {
      return Math.max(6, Math.round(var1 * this.k));
   }

   public float textWidth(String var1, float var2) {
      return this.font(var2).getWidth(var1) / this.k;
   }

   public void text(String var1, float var2, float var3, float var4, float var5, KitPixelCanvas.Align var6, float var7, int var8) {
      var8 = withAlpha(var8, this.alpha);
      if (var1 != null && !var1.isEmpty() && var8 >>> 24 >= 4) {
         int var9 = this.fontPx(var7);
         FLPVFont var10 = FLPVFont.getNoAA(var9);
         float var11 = var10.getWidth(var1);
         float var12 = this.originX + var2 * this.k;
         float var13 = this.originY + var3 * this.k;
         float var14 = var4 * this.k;
         float var15 = var5 * this.k;

         float var16 = switch (var6) {
            case LEFT -> var12;
            case CENTER -> var12 + (var14 - var11) / 2.0F;
            case RIGHT -> var12 + var14 - var11;
         };
         if (UiFont.here()) {
            var10.draw(this.graphics.pose(), var1, Math.round(var16), Math.round(var10.getYForBox(var13, var15)), var8);
         } else {
            float[] var17 = caps(var9);
            var10.draw(this.graphics.pose(), var1, var16, var13 + (var15 - var17[0]) / 2.0F - var17[1], var8);
         }
      }
   }

   public void text(String var1, float var2, float var3, float var4, float var5, int var6) {
      this.text(var1, var2, var3, 1000.0F, var4, KitPixelCanvas.Align.LEFT, var5, var6);
   }

   public String fit(String var1, float var2, float var3) {
      if (var1 != null && !(this.textWidth(var1, var3) <= var2)) {
         String var4 = "...";
         int var5 = var1.length();

         while (var5 > 0 && this.textWidth(var1.substring(0, var5).stripTrailing() + var4, var3) > var2) {
            var5--;
         }

         return var5 <= 0 ? var4 : var1.substring(0, var5).stripTrailing() + var4;
      } else {
         return var1;
      }
   }

   public float sizeToFit(String var1, float var2, float... var3) {
      for (float var7 : var3) {
         if (this.textWidth(var1, var7) <= var2) {
            return var7;
         }
      }

      return var3[var3.length - 1];
   }

   public void item(ItemStack var1, float var2, float var3, float var4) {
      if (!var1.isEmpty()) {
         int var5 = this.px(var2);
         int var6 = this.py(var3);
         int var7 = this.px(var2 + var4) - var5;
         int var9 = var5 + (var7 - var7) / 2;
         int var10 = var6 + (var7 - var7) / 2;
         this.graphics
            .enableScissor(
               (int)Math.floor(var5 / this.guiScale),
               (int)Math.floor(var6 / this.guiScale),
               (int)Math.ceil((var5 + var7) / this.guiScale),
               (int)Math.ceil((var6 + var7) / this.guiScale)
            );
         PoseStack var11 = this.graphics.pose();
         var11.pushPose();
         var11.translate(var9, var10, 0.0F);
         float var12 = var7 / 16.0F;
         var11.scale(var12, var12, var12);
         this.graphics.renderItem(var1, 0, 0);
         var11.popPose();
         this.graphics.disableScissor();
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
      }
   }

   public static int withAlpha(int var0, float var1) {
      int var2 = Mth.clamp(Math.round((var0 >>> 24) * var1), 0, 255);
      return var2 << 24 | var0 & 16777215;
   }

   public static int mix(int var0, int var1, float var2) {
      var2 = Mth.clamp(var2, 0.0F, 1.0F);
      int var3 = Math.round(Mth.lerp(var2, var0 >>> 24, var1 >>> 24));
      int var4 = Math.round(Mth.lerp(var2, var0 >> 16 & 0xFF, var1 >> 16 & 0xFF));
      int var5 = Math.round(Mth.lerp(var2, var0 >> 8 & 0xFF, var1 >> 8 & 0xFF));
      int var6 = Math.round(Mth.lerp(var2, var0 & 0xFF, var1 & 0xFF));
      return var3 << 24 | var4 << 16 | var5 << 8 | var6;
   }

   private static float[] caps(int var0) {
      return CAPS.computeIfAbsent(var0, var0x -> {
         int var1 = Math.round(var0x.intValue() * 1.25F);
         float var2 = var1 * 0.7F;
         float var3 = (var1 - var2) * 0.35F;

         try {
            Font var4 = tenFont().deriveFont(var0x.intValue() * 2.0F);
            Graphics2D var5 = new BufferedImage(1, 1, 2).createGraphics();
            var5.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
            var5.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            var5.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
            FontMetrics var6 = var5.getFontMetrics(var4);
            var1 = Math.max(1, Math.round(var6.getHeight() * 0.5F));
            var2 = var1 * 0.7F;
            var3 = (var1 - var2) * 0.35F;
            Rectangle2D var7 = var4.createGlyphVector(var5.getFontRenderContext(), "HEДT").getVisualBounds();
            if (var7.getHeight() > 0.0) {
               var2 = (float)(var7.getHeight() * 0.5);
               var3 = (float)((var6.getAscent() + var7.getY()) * 0.5);
            }

            var5.dispose();
         } catch (Throwable var8) {
         }

         return new float[]{var2, var3};
      });
   }

   private static Font tenFont() throws Exception {
      Font var0 = ten;
      if (var0 == null) {
         try (InputStream var1 = KitPixelCanvas.class.getResourceAsStream("/assets/flpv/font/minecraft_ten_two.ttf")) {
            var0 = var1 != null ? Font.createFont(0, var1) : new Font("SansSerif", 0, 20);
         }

         ten = var0;
      }

      return var0;
   }

   public static enum Align {
      LEFT,
      CENTER,
      RIGHT;
   }
}
