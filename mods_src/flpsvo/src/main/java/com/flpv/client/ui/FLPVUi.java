package com.flpv.client.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class FLPVUi {
   public static final int ACCENT_BRIGHT = -2307672;
   public static final int ACCENT_DARK = -13620702;
   public static final int ACCENT_MID = -8756160;
   public static final int PANEL_BG = -1441919990;
   public static final int PANEL_BG_DARK = -871297268;
   public static final int CONTROL_BG = 1427312909;
   public static final int CONTROL_HOVER = -2008400856;
   public static final int CONTROL_ACTIVE = -1154471390;
   public static final int BORDER = 1155320232;
   public static final int BORDER_SOFT = 584894888;
   public static final int TEXT = -1;
   public static final int TEXT_MUTED = -4675444;
   public static final int TEXT_DISABLED = -9740467;
   public static final int TEXT_SHADOW = -16777216;
   public static final int ACCENT = -2307672;

   private FLPVUi() {
   }

   public static int getThemeColor() {
      return -2307672;
   }

   public static void drawGlowOutline(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      outline(var0, var1, var2, var3, var4, var5);
   }

   public static void panel(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      var0.fill(var1, var2, var1 + var3, var2 + var4, -1441919990);
   }

   public static void panel(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      var0.fill(var1, var2, var1 + var3, var2 + var4, -1441919990);
      if (var5 != 0) {
         outline(var0, var1, var2, var3, var4, var5);
      }
   }

   public static void control(GuiGraphics var0, int var1, int var2, int var3, int var4, boolean var5, boolean var6) {
      int var7;
      int var8;
      if (var6) {
         var7 = -1154471390;
         var8 = -2307672;
      } else if (var5) {
         var7 = -2008400856;
         var8 = -1428371032;
      } else {
         var7 = 1427312909;
         var8 = 870107560;
      }

      var0.fill(var1, var2, var1 + var3, var2 + var4, var7);
      outline(var0, var1, var2, var3, var4, var8);
   }

   public static void outline(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      var0.fill(var1, var2, var1 + var3, var2 + 1, var5);
      var0.fill(var1, var2 + var4 - 1, var1 + var3, var2 + var4, var5);
      var0.fill(var1, var2 + 1, var1 + 1, var2 + var4 - 1, var5);
      var0.fill(var1 + var3 - 1, var2 + 1, var1 + var3, var2 + var4 - 1, var5);
   }

   public static int centerInRow(int var0, int var1, int var2) {
      return var0 + (var1 - var2) / 2;
   }

   public static void drawRoundedRect(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      var0.fill(var1 + 2, var2, var1 + var3 - 2, var2 + 1, var5);
      var0.fill(var1 + 1, var2 + 1, var1 + var3 - 1, var2 + 2, var5);
      var0.fill(var1, var2 + 2, var1 + var3, var2 + var4 - 2, var5);
      var0.fill(var1 + 1, var2 + var4 - 2, var1 + var3 - 1, var2 + var4 - 1, var5);
      var0.fill(var1 + 2, var2 + var4 - 1, var1 + var3 - 2, var2 + var4, var5);
   }

   public static void drawRoundedOutline(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      var0.fill(var1 + 2, var2, var1 + var3 - 2, var2 + 1, var5);
      var0.fill(var1 + 2, var2 + var4 - 1, var1 + var3 - 2, var2 + var4, var5);
      var0.fill(var1, var2 + 2, var1 + 1, var2 + var4 - 2, var5);
      var0.fill(var1 + var3 - 1, var2 + 2, var1 + var3, var2 + var4 - 2, var5);
      var0.fill(var1 + 1, var2 + 1, var1 + 2, var2 + 2, var5);
      var0.fill(var1 + var3 - 2, var2 + 1, var1 + var3 - 1, var2 + 2, var5);
      var0.fill(var1 + 1, var2 + var4 - 2, var1 + 2, var2 + var4 - 1, var5);
      var0.fill(var1 + var3 - 2, var2 + var4 - 2, var1 + var3 - 1, var2 + var4 - 1, var5);
   }

   public static void text(GuiGraphics var0, Font var1, String var2, int var3, int var4, int var5) {
      var0.drawString(var1, var2, var3, var4, var5, true);
   }

   public static void textScaled(GuiGraphics var0, Font var1, String var2, int var3, int var4, int var5, float var6) {
      var0.pose().pushPose();
      var0.pose().scale(var6, var6, 1.0F);
      float var7 = var3 / var6;
      float var8 = var4 / var6;
      int var9 = Math.round(var7);
      int var10 = Math.round(var8);
      var0.drawString(var1, var2, var9, var10, var5, true);
      var0.pose().popPose();
   }

   public static void centeredText(GuiGraphics var0, Font var1, String var2, int var3, int var4, int var5) {
      text(var0, var1, var2, var3 - var1.width(var2) / 2, var4, var5);
   }

   public static boolean contains(int var0, int var1, int var2, int var3, double var4, double var6) {
      return var4 >= var0 && var4 < var0 + var2 && var6 >= var1 && var6 < var1 + var3;
   }
}
