package ivf.forge.client.launcher;

import ivf.forge.launcher.Zu23Entity;
import net.minecraft.client.gui.GuiGraphics;

public final class FilmSights {
   private FilmSights() {
   }

   public static void zap23(GuiGraphics g, Zu23Entity gun, int w, int h) {
      LauncherSights.filmZap23(g, gun, w, h);
   }
}
