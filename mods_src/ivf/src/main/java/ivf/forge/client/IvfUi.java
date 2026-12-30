package ivf.forge.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

final class IvfUi {
   static final int PANEL = -1728053248;
   static final int BUTTON = -1728053248;
   static final int BUTTON_HOVER = -1724895184;
   static final int BUTTON_CHOSEN = -1726605802;
   static final int ROW = 1493172224;
   static final int OUTLINE = -1275068417;
   static final int OUTLINE_DIM = 1509949439;
   static final int DIVIDER = -1;
   static final int TEXT = -1;
   static final int DIM = -5921371;
   static final int WARNING = -8090;
   static final int WELL = -1291845632;
   static final int BLOCK = -10855846;
   static final int TRACK = -7566196;

   private IvfUi() {
   }

   static void pixelPanel(GuiGraphics g, int x, int y, int w, int h, int corner, int color) {
      int c = Math.min(corner, Math.min(w, h) / 2);
      g.fill(x, y + c, x + w, y + h - c, color);

      for (int row = 0; row < c; row++) {
         int inset = c - row;
         g.fill(x + inset, y + row, x + w - inset, y + row + 1, color);
         g.fill(x + inset, y + h - row - 1, x + w - inset, y + h - row, color);
      }
   }

   static void pixelOutline(GuiGraphics g, int x, int y, int w, int h, int corner, int color) {
      int c = Math.min(corner, Math.min(w, h) / 2);
      g.fill(x + c, y, x + w - c, y + 1, color);
      g.fill(x + c, y + h - 1, x + w - c, y + h, color);
      g.fill(x, y + c, x + 1, y + h - c, color);
      g.fill(x + w - 1, y + c, x + w, y + h - c, color);

      for (int row = 1; row < c; row++) {
         int inset = c - row;
         g.fill(x + inset, y + row, x + inset + 1, y + row + 1, color);
         g.fill(x + w - inset - 1, y + row, x + w - inset, y + row + 1, color);
         g.fill(x + inset, y + h - row - 1, x + inset + 1, y + h - row, color);
         g.fill(x + w - inset - 1, y + h - row - 1, x + w - inset, y + h - row, color);
      }
   }

   static void panel(GuiGraphics g, int x, int y, int w, int h, int corner, int fill, int outline) {
      pixelPanel(g, x, y, w, h, corner, fill);
      pixelOutline(g, x, y, w, h, corner, outline);
   }

   static void text(GuiGraphics g, Font font, String text, int x, int y, int color, float scale) {
      g.pose().pushPose();
      g.pose().translate(x, y, 0.0F);
      g.pose().scale(scale, scale, 1.0F);
      g.drawString(font, text, 0, 0, color, false);
      g.pose().popPose();
   }

   static void textRight(GuiGraphics g, Font font, String text, int right, int y, int color, float scale) {
      text(g, font, text, right - Math.round(font.width(text) * scale), y, color, scale);
   }

   static void paragraph(GuiGraphics g, Font font, String text, int x, int y, int width, int lines, int color, float scale) {
      g.pose().pushPose();
      g.pose().translate(x, y, 0.0F);
      g.pose().scale(scale, scale, 1.0F);
      int line = 0;

      for (FormattedCharSequence content : font.split(Component.literal(text), Math.round(width / scale))) {
         if (line == lines) {
            break;
         }

         g.drawString(font, content, 0, line++ * 10, color, false);
      }

      g.pose().popPose();
   }

   static String fit(Font font, String text, int width, float scale) {
      return font.width(text) * scale <= width ? text : font.plainSubstrByWidth(text, Math.max(0, Math.round(width / scale) - font.width("…"))) + "…";
   }

   static void disc(GuiGraphics g, int cx, int cy, int radius, int color) {
      for (int dy = -radius; dy <= radius; dy++) {
         int half = (int)Math.round(Math.sqrt(radius * radius - dy * dy + 0.25));
         g.fill(cx - half, cy + dy, cx + half, cy + dy + 1, color);
      }
   }
}
