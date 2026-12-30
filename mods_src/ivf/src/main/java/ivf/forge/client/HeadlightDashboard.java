package ivf.forge.client;

import ivf.humvee.light.LightMode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

final class HeadlightDashboard {
   private static final String[] ICON = new String[]{
      "....###.......",
      "..##..#..####.",
      ".#....#.......",
      "#.....#..####.",
      "#.....#.......",
      "#.....#..####.",
      "#.....#.......",
      ".#....#..####.",
      "..##..#.......",
      "....###.......",
      "..............",
      ".............."
   };
   static final int X = 76;
   static final int Y = 40;
   static final int TEXT_X = 94;
   static final int TEXT_W = 56;
   static final int OFF = -11513776;
   static final int LOW = -8529089;
   static final int HIGH = -11891457;
   private static final Component[] WORDS = new Component[]{
      DashboardStyle.translated("hud.ivf.dashboard.lights_off"),
      DashboardStyle.translated("hud.ivf.dashboard.lights_low"),
      DashboardStyle.translated("hud.ivf.dashboard.lights_high")
   };

   private HeadlightDashboard() {
   }

   static int color(LightMode mode) {
      return mode == LightMode.HIGH ? -11891457 : (mode == LightMode.LOW ? -8529089 : -11513776);
   }

   static Component words(LightMode mode) {
      return WORDS[mode == LightMode.HIGH ? 2 : (mode == LightMode.LOW ? 1 : 0)];
   }

   static void draw(GuiGraphics g, LightMode mode) {
      int color = DashboardStyle.a(color(mode));

      for (int row = 0; row < ICON.length; row++) {
         for (int col = 0; col < ICON[row].length(); col++) {
            if (ICON[row].charAt(col) == '#') {
               g.fill(76 + col, 41 + row, 76 + col + 1, 42 + row, color);
            }
         }
      }

      DashboardStyle.inBox(g, words(mode), 94, 41, 56, 10, mode == LightMode.OFF ? -7368817 : color(mode), 1, false);
   }
}
