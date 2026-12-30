package com.fullfud.fullfud.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

public final class ControllerStickView {
   public static final int SIZE = 88;

   private ControllerStickView() {
   }

   public static void render(GuiGraphics g, int x, int y, float horizontal, float vertical, boolean target, float targetX, float targetY) {
      ControllerUi.pixelPanel(g, x, y, 88, 88, 3, target ? -1339081661 : -2144522187);
      int centerX = x + 44;
      int centerY = y + 44;
      g.fill(centerX, y + 8, centerX + 1, y + 88 - 8, 419430399);
      g.fill(x + 8, centerY, x + 88 - 8, centerY + 1, 419430399);
      if (target) {
         int tx = position(x, targetX);
         int ty = position(y, -targetY);
         g.fill(tx - 7, ty - 7, tx + 8, ty + 8, 1077892711);
         g.fill(tx - 2, ty - 2, tx + 3, ty + 3, -4404524);
      }

      int px = position(x, horizontal);
      int py = position(y, -vertical);
      g.fill(px - 3, py - 3, px + 4, py + 4, -1841689);
   }

   private static int position(int origin, float value) {
      if (!Float.isFinite(value)) {
         value = 0.0F;
      }

      return origin + 44 + Math.round(Mth.clamp(value, -1.0F, 1.0F) * 36.0F);
   }
}
