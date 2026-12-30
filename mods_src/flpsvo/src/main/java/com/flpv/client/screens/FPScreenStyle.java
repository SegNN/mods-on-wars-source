package com.flpv.client.screens;

import com.flpv.client.ui.FLPVFont;
import com.fpsvo.client.menu.SvoLoadingSlides;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

public final class FPScreenStyle {
   public static final int BG = -15921907;
   public static final int BG_2 = -15592942;
   public static final int PANEL = -15329770;
   public static final int PANEL_HI = -14935012;
   public static final int LINE = -14013910;
   public static final int LINE_HI = -12763843;
   public static final int ORANGE = -13721089;
   public static final int ORANGE_HOT = -13392897;
   public static final int ORANGE_DIM = -15514517;
   public static final int ORANGE_TINT = -15919840;
   public static final int TEXT = -855310;
   public static final int MUTED = -6645094;
   public static final int DIM = -10724260;
   public static final int DARK_TEXT = -15921907;
   private static final ResourceLocation LOGO_ID = new ResourceLocation("flpv", "screens/logo_dyn");
   private static final String LOGO_PATH = "/assets/flpv/textures/gui/screens/logo.png";
   private static int logoState;

   private FPScreenStyle() {
   }

   public static int fade(int var0, float var1) {
      int var2 = Math.round((var0 >>> 24 & 0xFF) * Math.max(0.0F, Math.min(1.0F, var1)));
      return var2 << 24 | var0 & 16777215;
   }

   public static void fill(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      if (var5 >>> 24 != 0) {
         var0.fill(RenderType.guiOverlay(), var1, var2, var3, var4, var5);
      }
   }

   public static void frame(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      fill(var0, var1, var2, var1 + var3, var2 + 1, var5);
      fill(var0, var1, var2 + var4 - 1, var1 + var3, var2 + var4, var5);
      fill(var0, var1, var2 + 1, var1 + 1, var2 + var4 - 1, var5);
      fill(var0, var1 + var3 - 1, var2 + 1, var1 + var3, var2 + var4 - 1, var5);
   }

   public static void background(GuiGraphics var0, int var1, int var2, float var3) {
      fill(var0, 0, 0, var1, var2, fade(-15921907, var3));
      int var4 = var2 / 3;
      var0.fillGradient(RenderType.guiOverlay(), 0, var4, var1, var2 / 2, fade(1184274, var3), fade(-15592942, var3), 0);
      var0.fillGradient(RenderType.guiOverlay(), 0, var2 / 2, var1, var2 - var4, fade(-15592942, var3), fade(1184274, var3), 0);
      int var5 = fade(167772159, var3);

      for (byte var6 = 24; var6 < var1; var6 += 24) {
         fill(var0, var6, 0, var6 + 1, var2, var5);
      }

      for (byte var7 = 24; var7 < var2; var7 += 24) {
         fill(var0, 0, var7, var1, var7 + 1, var5);
      }

      accents(var0, var1, var2, var3);
   }

   public static void loadingBackground(GuiGraphics var0, int var1, int var2, float var3) {
      if (!SvoLoadingSlides.paint(var0, var1, var2, var3)) {
         background(var0, var1, var2, var3);
      } else {
         var0.fillGradient(RenderType.guiOverlay(), 0, 0, var1, var2 / 2, fade(1711276032, var3), fade(637534208, var3), 0);
         var0.fillGradient(RenderType.guiOverlay(), 0, var2 / 2, var1, var2, fade(637534208, var3), fade(-1610612736, var3), 0);
         accents(var0, var1, var2, var3);
      }
   }

   private static void accents(GuiGraphics var0, int var1, int var2, float var3) {
      fill(var0, 0, 0, var1, 2, fade(-13721089, var3));
      fill(var0, 0, var2 - 1, var1, var2, fade(-15514517, var3));
      byte var4 = 8;
      int var5 = Math.max(8, Math.min(var1, var2) / 24);
      byte var6 = 2;
      int var7 = fade(-13721089, var3 * 0.85F);
      fill(var0, var4, var4 + 2, var4 + var5, var4 + 2 + var6, var7);
      fill(var0, var4, var4 + 2, var4 + var6, var4 + 2 + var5, var7);
      fill(var0, var1 - var4 - var5, var4 + 2, var1 - var4, var4 + 2 + var6, var7);
      fill(var0, var1 - var4 - var6, var4 + 2, var1 - var4, var4 + 2 + var5, var7);
      fill(var0, var4, var2 - var4 - var6, var4 + var5, var2 - var4, var7);
      fill(var0, var4, var2 - var4 - var5, var4 + var6, var2 - var4, var7);
      fill(var0, var1 - var4 - var5, var2 - var4 - var6, var1 - var4, var2 - var4, var7);
      fill(var0, var1 - var4 - var6, var2 - var4 - var5, var1 - var4, var2 - var4, var7);
   }

   private static boolean logoReady() {
      if (logoState == 0) {
         logoState = -1;

         try (InputStream var0 = FPScreenStyle.class.getResourceAsStream("/assets/flpv/textures/gui/screens/logo.png")) {
            if (var0 != null) {
               NativeImage var1 = NativeImage.read(var0);
               Minecraft.getInstance().getTextureManager().register(LOGO_ID, new DynamicTexture(var1));
               logoState = 1;
            }
         } catch (Throwable var5) {
            logoState = -1;
         }
      }

      return logoState == 1;
   }

   public static void shield(GuiGraphics var0, int var1, int var2, int var3, float var4) {
      if (logoReady()) {
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         var0.setColor(1.0F, 1.0F, 1.0F, Math.max(0.0F, Math.min(1.0F, var4)));
         var0.blit(LOGO_ID, var1, var2, var3, var3, 0.0F, 0.0F, 16, 16, 16, 16);
         var0.setColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.disableBlend();
      }
   }

   public static int lockup(GuiGraphics var0, int var1, int var2, int var3, float var4, float var5) {
      FLPVFont var6 = FLPVFont.get(var4);
      int var7 = Math.max(4, var3 / 5);
      int var8 = var6.width("FRONTPOLE");
      int var9 = var3 + var7 + var8;
      int var10 = var1 - var9 / 2;
      shield(var0, var10, var2, var3, var5);
      float var11 = var6.getYForBox(var2, var3);
      int var12 = Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, var5)));
      if (var12 > 0) {
         var6.draw(var0.pose(), "FRONTPOLE", var10 + var3 + var7, var11, var12 << 24 | 3056127);
      }

      return var3;
   }

   public static void bar(GuiGraphics var0, int var1, int var2, int var3, int var4, float var5, float var6) {
      frame(var0, var1 - 1, var2 - 1, var3 + 2, var4 + 2, fade(-12763843, var6));
      fill(var0, var1, var2, var1 + var3, var2 + var4, fade(-16250872, var6));
      int var7 = Math.round(var3 * Math.max(0.0F, Math.min(1.0F, var5)));
      if (var7 > 0) {
         fill(var0, var1, var2, var1 + var7, var2 + var4, fade(-13721089, var6));
      }
   }

   public static void barRunning(GuiGraphics var0, int var1, int var2, int var3, int var4, long var5, float var7) {
      frame(var0, var1 - 1, var2 - 1, var3 + 2, var4 + 2, fade(-12763843, var7));
      fill(var0, var1, var2, var1 + var3, var2 + var4, fade(-16250872, var7));
      int var8 = Math.max(20, var3 / 4);
      float var9 = (float)(var5 % 1800L) / 1800.0F;
      float var10 = var9 < 0.5F ? var9 * 2.0F : 2.0F - var9 * 2.0F;
      var10 = var10 * var10 * (3.0F - 2.0F * var10);
      int var11 = var1 + Math.round((var3 - var8) * var10);
      int var12 = Math.max(var11, var1);
      int var13 = Math.min(var11 + var8, var1 + var3);
      if (var13 > var12) {
         fill(var0, var12, var2, var13, var2 + var4, fade(-13721089, var7));
      }
   }

   public static void textCentered(GuiGraphics var0, String var1, int var2, int var3, int var4, int var5) {
      Font var6 = Minecraft.getInstance().font;
      if (var5 <= 1) {
         var0.drawString(var6, var1, var2 - var6.width(var1) / 2, var3, var4, false);
      } else {
         var0.pose().pushPose();
         var0.pose().translate(var2 - var6.width(var1) * var5 / 2.0F, var3, 0.0F);
         var0.pose().scale(var5, var5, 1.0F);
         var0.drawString(var6, var1, 0, 0, var4, false);
         var0.pose().popPose();
      }
   }

   public static void plate(GuiGraphics var0, int var1, int var2, int var3, int var4, String var5, boolean var6, FPScreenStyle.Kind var7, boolean var8) {
      Font var9 = Minecraft.getInstance().font;
      int var10;
      int var11;
      int var12;
      switch (var7) {
         case PRIMARY:
            var10 = var6 ? -13392897 : -13721089;
            var11 = var6 ? -7681281 : -11685889;
            var12 = -15921907;
            break;
         case OUTLINE:
            var10 = var6 ? -15656150 : -14935012;
            var11 = -13721089;
            var12 = var6 ? -1 : -855310;
            break;
         default:
            var10 = var6 ? -14277082 : -14935012;
            var11 = var6 ? -13721089 : -12763843;
            var12 = var6 ? -1 : -855310;
      }

      if (!var8) {
         var10 = -15329770;
         var11 = -14013910;
         var12 = -10724260;
      }

      fill(var0, var1 + 1, var2 + 2, var1 + var3 + 1, var2 + var4 + 2, 1711276032);
      fill(var0, var1, var2, var1 + var3, var2 + var4, var10);
      frame(var0, var1, var2, var3, var4, var11);
      String var13 = var5;
      if (var9.width(var5) > var3 - 6) {
         var13 = var9.plainSubstrByWidth(var5, var3 - 10) + "…";
      }

      var0.drawString(var9, var13, var1 + (var3 - var9.width(var13)) / 2, var2 + (var4 - 8) / 2, var12, false);
   }

   public static enum Kind {
      PRIMARY,
      OUTLINE,
      DARK;
   }
}
