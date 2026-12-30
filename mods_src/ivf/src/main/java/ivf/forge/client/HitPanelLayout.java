package ivf.forge.client;

public final class HitPanelLayout {
   public static final int BASE_WIDTH = 350;
   public static final int BASE_HEIGHT = 240;
   public static final int OLD_WIDTH = 140;
   public static final int OLD_HEIGHT = 96;
   public static final double MAX_FRACTION = 0.45;

   private HitPanelLayout() {
   }

   public static HitPanelLayout.Rect of(int windowWidth, int windowHeight, int top) {
      if (windowWidth > 0 && windowHeight > 0) {
         double fit = Math.min(1.0, Math.min(0.45 * windowWidth / 350.0, 0.45 * windowHeight / 240.0));
         int width = Math.max(1, (int)Math.floor(350.0 * fit));
         int height = Math.max(1, (int)Math.floor(240.0 * fit));
         double unit = width / 140.0;
         int y = Math.max(0, Math.min(top, windowHeight - height));
         return new HitPanelLayout.Rect(
            0, y, width, height, Math.max(1, (int)Math.round(unit)), Math.max(2, (int)Math.round(3.0 * unit)), (float)Math.max(1.0, unit)
         );
      } else {
         return new HitPanelLayout.Rect(0, 0, 0, 0, 1, 1, 1.0F);
      }
   }

   public record Rect(int x, int y, int width, int height, int border, int inset, float lineWidth) {
   }
}
