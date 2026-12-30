package ivf.humvee.dash;

public final class DashAtlas {
   public static final int SIZE = 128;
   public static final int BIG = 24;
   public static final int SMALL = 16;
   public static final int GLYPH_W = 3;
   public static final int GLYPH_H = 5;
   public static final int LENS = 8;
   public static final String GLYPHS = "0123456789-NESWRDPLKMHV";
   public static final float WHITE_U = 0.98046875F;
   public static final float WHITE_V = 0.98046875F;

   private DashAtlas() {
   }

   public static int faceX(CabinDash.Gauge gauge, boolean big) {
      return big ? gauge.ordinal() % 5 * 24 : gauge.ordinal() % 8 * 16;
   }

   public static int faceY(CabinDash.Gauge gauge, boolean big) {
      return big ? gauge.ordinal() / 5 * 24 : 72 + gauge.ordinal() / 8 * 16;
   }

   public static int glyphX(int glyph) {
      return glyph % 32 * 4;
   }

   public static int glyphY(int glyph) {
      return 104 + glyph / 32 * 6;
   }

   public static int lensX(CabinDash.Lamp lamp) {
      return lamp.ordinal() * 8;
   }

   public static int lensY() {
      return 112;
   }

   public static int glyph(char c) {
      return "0123456789-NESWRDPLKMHV".indexOf(c);
   }
}
