package com.fullfud.fullfud.client;

import com.fullfud.fullfud.core.network.packet.ShahedStatusPacket;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class ShahedOsdHudRenderer {
   private static final int COLS = 30;
   private static final int ROWS = 16;
   private static final int FOREGROUND = -723730;
   private static final int ACCENT = -8549;
   private static final int BACKGROUND = -872415232;
   private static final BfGlyphFont FONT = new BfGlyphFont();
   private static final BfGlyphFont RETICLE_FONT = new BfGlyphFont(
      new ResourceLocation("fullfud", "osd/crosshair_thin.mcm"),
      new ResourceLocation("fullfud", "osd/default.mcm"),
      new ResourceLocation("fullfud", "osd/betaflight.mcm")
   );

   private ShahedOsdHudRenderer() {
   }

   public static void render(
      GuiGraphics graphics,
      int width,
      int height,
      ShahedStatusPacket status,
      Vec3 position,
      float yaw,
      double operatorDistance,
      long elapsedSeconds,
      String craft,
      boolean showReticle
   ) {
      if (graphics != null && status != null && position != null) {
         FONT.ensureLoaded();
         if (FONT.isLoaded()) {
            RETICLE_FONT.ensureLoaded();
            int preferredCellH = Mth.clamp(height / 20, 14, 18);
            int preferredCellW = Math.round(preferredCellH * 0.9444444F);
            float fit = Math.min(1.0F, Math.min((width - 24.0F) / (30 * preferredCellW), (height - 24.0F) / (16 * preferredCellH)));
            int cellH = Math.max(1, Math.round(preferredCellH * Math.max(0.1F, fit)));
            int cellW = Math.max(1, Math.round(preferredCellW * Math.max(0.1F, fit)));
            float scale = Math.min(1.0F, cellH / 18.0F);
            int gridX = (width - 30 * cellW) / 2;
            int gridY = (height - 16 * cellH) / 2;
            int left = gridX + cellW;
            int right = gridX + 29 * cellW;
            int heading = Math.floorMod(Math.round(yaw + 180.0F), 360);
            int speed = Mth.clamp(Math.round(status.groundSpeed() * 3.6F), 0, 999);
            int altitude = Mth.clamp((int)Math.round(position.y), -999, 9999);
            int power = Mth.clamp(Math.round(status.thrust() * 100.0F), 0, 100);
            double fuel = Double.isFinite(status.fuelKg()) ? Math.max(0.0, (double)status.fuelKg()) : 0.0;
            draw(graphics, craft, left, rowY(gridY, cellH, 1, scale), scale, -723730);
            drawCentered(graphics, String.format(Locale.ROOT, "HDG %03d", heading), width / 2, rowY(gridY, cellH, 1, scale), scale, -723730);
            drawRight(graphics, formatTime(elapsedSeconds), right, rowY(gridY, cellH, 1, scale), scale, -723730);
            draw(graphics, "SPD " + speed + "KMH", left, rowY(gridY, cellH, 5, scale), scale, -723730);
            draw(graphics, "ALT " + altitude + "M", left, rowY(gridY, cellH, 6, scale), scale, -723730);
            drawRight(graphics, "RNG " + formatDistance(operatorDistance), right, rowY(gridY, cellH, 5, scale), scale, -723730);
            drawRight(graphics, String.format(Locale.ROOT, "FUEL %.1fKG", fuel), right, rowY(gridY, cellH, 6, scale), scale, -8549);
            draw(graphics, "PWR " + power + "%", left, rowY(gridY, cellH, 14, scale), scale, -723730);
            if (showReticle) {
               drawReticle(graphics, width / 2, height / 2, scale);
            }
         }
      }
   }

   private static void drawReticle(GuiGraphics graphics, int centerX, int centerY, float scale) {
      BfGlyphFont font = RETICLE_FONT.isLoaded() ? RETICLE_FONT : FONT;
      int glyphW = glyphWidth(scale);
      int glyphH = Math.max(1, Math.round(18.0F * scale));
      int x = centerX - glyphW * 3 / 2;
      int y = centerY - glyphH / 2;
      font.drawCodeScaled(graphics, 114, x, y, scale, -723730, -872415232);
      font.drawCodeScaled(graphics, 115, x + glyphW, y, scale, -723730, -872415232);
      font.drawCodeScaled(graphics, 116, x + glyphW * 2, y, scale, -723730, -872415232);
   }

   private static String formatDistance(double distance) {
      if (!Double.isFinite(distance) || distance < 0.0) {
         return "--";
      } else {
         return distance < 1000.0 ? Math.round(distance) + "M" : String.format(Locale.ROOT, "%.1fKM", distance / 1000.0);
      }
   }

   private static String formatTime(long seconds) {
      long safe = Math.max(0L, seconds);
      return String.format(Locale.ROOT, "%02d:%02d", safe / 60L, safe % 60L);
   }

   private static int rowY(int gridY, int cellH, int row, float scale) {
      return gridY + row * cellH + (cellH - Math.max(1, Math.round(18.0F * scale))) / 2;
   }

   private static int glyphWidth(float scale) {
      return Math.max(1, Math.round(12.0F * scale));
   }

   private static void drawCentered(GuiGraphics graphics, String text, int centerX, int y, float scale, int color) {
      draw(graphics, text, centerX - text.length() * glyphWidth(scale) / 2, y, scale, color);
   }

   private static void drawRight(GuiGraphics graphics, String text, int rightX, int y, float scale, int color) {
      draw(graphics, text, rightX - text.length() * glyphWidth(scale), y, scale, color);
   }

   private static void draw(GuiGraphics graphics, String text, int x, int y, float scale, int color) {
      int step = glyphWidth(scale);

      for (int i = 0; i < text.length(); i++) {
         FONT.drawCodeScaled(graphics, text.charAt(i) & 255, x + i * step, y, scale, color, -872415232);
      }
   }
}
