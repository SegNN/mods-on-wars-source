package com.fullfud.fullfud.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public final class ControllerUi {
   public static final int PANEL_FILL = -702997730;
   public static final int BORDER = 687865855;
   public static final int TEXT = -1841689;
   public static final int TEXT_MUTED = -6051665;
   public static final int TEXT_ACCENT = -4404524;
   public static final int TEXT_OK = -5586513;
   public static final int TEXT_WARN = -3164275;
   public static final int SLIDER_TRACK = -4404524;

   private ControllerUi() {
   }

   public static void renderBackdrop(GuiGraphics g, int w, int h) {
      g.fill(0, 0, w, h, -1946157056);
   }

   public static void renderPanel(GuiGraphics g, int x, int y, int w, int h) {
      pixelPanel(g, x, y, w, h, 4, -702997730);
   }

   public static void pixelPanel(GuiGraphics g, int x, int y, int w, int h, int corner, int color) {
      int c = Math.min(corner, Math.min(w, h) / 2);
      g.fill(x, y + c, x + w, y + h - c, color);

      for (int row = 0; row < c; row++) {
         int inset = c - row;
         g.fill(x + inset, y + row, x + w - inset, y + row + 1, color);
         g.fill(x + inset, y + h - row - 1, x + w - inset, y + h - row, color);
      }
   }

   public static void instruction(GuiGraphics g, Font font, ControllerInstruction animation, Component text, int x, int y, int width) {
      Component visible = Component.literal(animation.visible(text.getString(), System.nanoTime()));
      int line = 0;

      for (FormattedCharSequence content : font.split(visible, width)) {
         g.drawString(font, content, x, y + line++ * 13, -1841689, false);
      }
   }

   public static void steps(GuiGraphics g, int x, int y, int step, int count) {
      for (int i = 0; i < count; i++) {
         pixelPanel(g, x + i * 12, y, 7, 7, 2, i < step ? -5586513 : (i == step ? -4404524 : 1346191687));
      }
   }

   public static void header(GuiGraphics g, Font font, Component title, int x, int y, int w) {
      g.drawString(font, title, x + 12, y + 12, -1841689, false);
   }

   public static void text(GuiGraphics g, Font font, Component text, int x, int y, int w, int color) {
      g.drawString(font, fitText(font, text, w), x, y, color, false);
   }

   public static void paragraph(GuiGraphics g, Font font, Component text, int x, int y, int w) {
      int line = 0;

      for (FormattedCharSequence content : font.split(text, w)) {
         if (line == 3) {
            break;
         }

         g.drawString(font, content, x, y + line++ * 12, -6051665, false);
      }
   }

   public static String fitText(Font font, Component text, int w) {
      return FpvHudUi.fitText(font, text, w);
   }

   public static void renderSlider(GuiGraphics g, int x, int y, int w, int h, boolean hovered, boolean active, double value, Component label) {
      pixelPanel(g, x, y, w, h, 2, active && hovered ? -1338162873 : -2144522187);
      int left = x + 8;
      int right = x + w - 8;
      int trackY = y + h - 5;
      int marker = left + (int)Math.round((right - left) * Math.max(0.0, Math.min(1.0, value)));
      g.fill(left, trackY, right, trackY + 1, 687865855);
      g.fill(left, trackY, marker, trackY + 1, -4404524);
      g.fill(marker - 1, trackY - 2, marker + 2, trackY + 3, -1841689);
      text(g, Minecraft.getInstance().font, label, x + 8, y + 5, w - 16, active ? -1841689 : -6051665);
   }
}
