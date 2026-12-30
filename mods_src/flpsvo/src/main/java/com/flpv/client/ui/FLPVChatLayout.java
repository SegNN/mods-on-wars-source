package com.flpv.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;

public final class FLPVChatLayout {
   public static final int PANEL_X = 8;
   public static final int PANEL_W = 236;
   public static final int BOTTOM_MARGIN = 60;
   public static final int INPUT_H = 16;
   public static final int TAB_BTN_W = 56;
   public static final int TAB_BTN_H = 16;
   public static final int TAB_GAP = 2;
   public static final int HISTORY_H = 110;
   public static final int HEADER_H = 13;
   public static final String[] TABS = new String[]{"РП", "НРП"};
   public static final int CHANNEL_W = 30;
   public static final int PANEL_BG = -652799216;
   public static final int HEADER_BG = 1075517203;
   public static final int INPUT_BG = -435287030;
   public static final int KEY_BG = -14410216;
   public static final int EDGE = -13423838;
   public static final int EDGE_LIGHT = -12963544;
   public static final int SAND = -2307672;
   public static final int SAND_LIGHT = -990520;
   public static final int SAND_DARK = -4217476;
   public static final int TEXT = -1055018;
   public static final int MUTED = -6056318;
   public static final int RED = -1552326;

   public static int channelX(int var0) {
      return 241 - (TABS.length - var0) * 32 + 2;
   }

   private FLPVChatLayout() {
   }

   public static int chatBottomY(int var0) {
      return var0 - 60;
   }

   public static int getInputY(int var0) {
      return chatBottomY(var0) - 16;
   }

   public static int getButtonsY(int var0) {
      return getInputY(var0) - 3;
   }

   public static int getHistoryBottomY(int var0) {
      return getInputY(var0) - 3;
   }

   public static int getHistoryTopY(int var0) {
      return getHistoryBottomY(var0) - 110;
   }

   public static int getHeaderY(int var0) {
      return getHistoryTopY(var0) - 13;
   }

   public static void applyInputBox(EditBox var0, int var1, Font var2) {
      if (var0 != null) {
         int var3 = getInputY(var1);
         byte var4 = 9;
         byte var5 = 14;
         int var6 = var3 + Math.max(1, (var5 - var4) / 2);
         var0.setX(14);
         var0.setY(var6);
         var0.setWidth(204);
         var0.setHeight(Math.max(var4 + 2, var5));
         var0.setBordered(false);
      }
   }

   public static double guiScale() {
      return Minecraft.getInstance().getWindow().getGuiScale();
   }

   public static void pxFill(GuiGraphics var0, double var1, double var3, double var5, double var7, int var9) {
      double var10 = guiScale();
      int var12 = (int)Math.round(var1 * var10);
      int var13 = (int)Math.round(var3 * var10);
      int var14 = (int)Math.round(var5 * var10);
      int var15 = (int)Math.round(var7 * var10);
      if (var14 > var12 && var15 > var13 && var9 >>> 24 != 0) {
         var0.pose().pushPose();
         var0.pose().scale((float)(1.0 / var10), (float)(1.0 / var10), 1.0F);
         var0.fill(var12, var13, var14, var15, var9);
         var0.pose().popPose();
      }
   }

   public static void pxFrame(GuiGraphics var0, double var1, double var3, double var5, double var7, int var9, int var10) {
      double var11 = guiScale();
      int var13 = (int)Math.round(var1 * var11);
      int var14 = (int)Math.round(var3 * var11);
      int var15 = (int)Math.round(var5 * var11);
      int var16 = (int)Math.round(var7 * var11);
      if (var15 - var13 >= 2 * var9 && var16 - var14 >= 2 * var9 && var10 >>> 24 != 0) {
         var0.pose().pushPose();
         var0.pose().scale((float)(1.0 / var11), (float)(1.0 / var11), 1.0F);
         var0.fill(var13, var14, var15, var14 + var9, var10);
         var0.fill(var13, var16 - var9, var15, var16, var10);
         var0.fill(var13, var14 + var9, var13 + var9, var16 - var9, var10);
         var0.fill(var15 - var9, var14 + var9, var15, var16 - var9, var10);
         var0.pose().popPose();
      }
   }

   public static void pxLineH(GuiGraphics var0, double var1, double var3, double var5, int var7, int var8) {
      double var9 = guiScale();
      int var11 = (int)Math.round(var1 * var9);
      int var12 = (int)Math.round(var3 * var9);
      int var13 = (int)Math.round(var5 * var9);
      if (var12 > var11 && var8 >>> 24 != 0) {
         var0.pose().pushPose();
         var0.pose().scale((float)(1.0 / var9), (float)(1.0 / var9), 1.0F);
         var0.fill(var11, var13, var12, var13 + var7, var8);
         var0.pose().popPose();
      }
   }

   public static void pxLineV(GuiGraphics var0, double var1, double var3, double var5, int var7, int var8) {
      double var9 = guiScale();
      int var11 = (int)Math.round(var1 * var9);
      int var12 = (int)Math.round(var3 * var9);
      int var13 = (int)Math.round(var5 * var9);
      if (var13 > var12 && var8 >>> 24 != 0) {
         var0.pose().pushPose();
         var0.pose().scale((float)(1.0 / var9), (float)(1.0 / var9), 1.0F);
         var0.fill(var11, var12, var11 + var7, var13, var8);
         var0.pose().popPose();
      }
   }

   public static int alpha(int var0, double var1) {
      int var3 = (int)Math.round((var0 >>> 24 & 0xFF) * Math.max(0.0, Math.min(1.0, var1)));
      return var3 << 24 | var0 & 16777215;
   }
}
