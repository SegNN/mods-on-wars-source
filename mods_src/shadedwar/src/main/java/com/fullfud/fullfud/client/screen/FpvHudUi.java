package com.fullfud.fullfud.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class FpvHudUi {
   public static final int SCREEN_OVERLAY = -1274409968;
   public static final int PANEL_FILL = -871492838;
   public static final int PANEL_FILL_LIGHT = -1206576349;
   public static final int BORDER = 1715951210;
   public static final int BORDER_STRONG = -1435662941;
   public static final int TEXT = 15199734;
   public static final int TEXT_MUTED = 10135738;
   public static final int TEXT_ACCENT = 10275071;
   public static final int TEXT_OK = 9431216;
   public static final int TEXT_WARN = 15777917;
   public static final int SLIDER_FILL = -1441127632;
   public static final int SLIDER_TRACK = -9587969;
   public static final int SLIDER_KNOB = -1577482;

   private FpvHudUi() {
   }

   public static void renderBackdrop(GuiGraphics graphics, int width, int height) {
      graphics.fill(0, 0, width, height, -1274409968);
   }

   public static void renderPanel(GuiGraphics graphics, int x, int y, int width, int height) {
      graphics.fill(x, y, x + width, y + height, -871492838);
      graphics.fill(x, y, x + width, y + 1, 1715951210);
      graphics.fill(x, y + height - 1, x + width, y + height, 1715951210);
      graphics.fill(x, y, x + 1, y + height, 1715951210);
      graphics.fill(x + width - 1, y, x + width, y + height, 1715951210);
   }

   public static void renderSectionHeader(GuiGraphics graphics, Font font, Component text, int x, int y, int width) {
      graphics.drawString(font, text, x, y, 15199734);
      int lineY = y + 9;
      graphics.fill(x, lineY, x + width, lineY + 1, 1715951210);
   }

   public static void drawMutedCentered(GuiGraphics graphics, Font font, Component text, int centerX, int y) {
      graphics.drawCenteredString(font, text, centerX, y, 10135738);
   }

   public static void drawAccentCentered(GuiGraphics graphics, Font font, Component text, int centerX, int y) {
      graphics.drawCenteredString(font, text, centerX, y, 10275071);
   }

   public static void renderSlider(GuiGraphics graphics, int x, int y, int width, int height, boolean hovered, boolean active, double value, Component label) {
      int fill = active ? (hovered ? -1206576349 : -1441127632) : -2012211941;
      if (active) {
         int var10000 = hovered ? -1435662941 : 1715951210;
      } else {
         int var18 = 1716543600;
      }

      renderPanel(graphics, x, y, width, height);
      graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, fill);
      int trackY = y + height - 4;
      int trackLeft = x + 8;
      int trackRight = x + width - 8;
      graphics.fill(trackLeft, trackY, trackRight, trackY + 1, 1715951210);
      int knobX = trackLeft + (int)Math.round((trackRight - trackLeft) * Math.max(0.0, Math.min(1.0, value)));
      graphics.fill(trackLeft, trackY, knobX, trackY + 1, -9587969);
      graphics.fill(knobX - 1, y + 4, knobX + 1, y + height - 4, -1577482);
      int textColor = active ? 15199734 : 10135738;
      Font font = Minecraft.getInstance().font;
      graphics.drawString(font, fitText(font, label, width - 16), x + 8, y + 6, textColor);
   }

   public static String fitText(Font font, Component text, int maxWidth) {
      return fitString(font, text == null ? "" : text.getString(), maxWidth);
   }

   public static String fitString(Font font, String text, int maxWidth) {
      if (text != null && !text.isEmpty() && maxWidth > 0) {
         if (font.width(text) <= maxWidth) {
            return text;
         } else {
            String suffix = "...";
            int suffixWidth = font.width("...");
            return maxWidth <= suffixWidth ? "" : font.plainSubstrByWidth(text, maxWidth - suffixWidth) + "...";
         }
      } else {
         return "";
      }
   }
}
