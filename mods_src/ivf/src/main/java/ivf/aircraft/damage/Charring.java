package ivf.aircraft.damage;

public final class Charring {
   public static final int LEVELS = 8;
   public static final double BLAZE_TIME = 2.5;
   public static final double FIRE_SHARE = 0.6;
   public static final double FIRE_TIME = 25.0;
   public static final double EMBERS_TIME = 15.0;

   private Charring() {
   }

   public static double step(double soot, Charring.Heat heat, double dt) {
      return switch (heat) {
         case NONE -> soot;
         case FIRE -> soot < 0.6 ? Math.min(0.6, soot + 0.6 * dt / 25.0) : soot;
         case BLAZE -> Math.min(1.0, soot + dt / 2.5);
         case EMBERS -> Math.min(1.0, soot + dt / 15.0);
      };
   }

   public static int level(double soot) {
      return soot <= 0.0 ? 0 : (soot >= 1.0 ? 8 : Math.max(1, Math.min(7, (int)Math.ceil(soot * 8.0 - 1.0E-9))));
   }

   public static int pixel(int abgr, int x, int y, int width, int level) {
      int a = abgr >>> 24;
      if (a != 0 && level > 0) {
         double cell = Math.max(4.0, width / 24.0);
         double fine = Math.max(2.0, width / 96.0);
         int r = abgr & 0xFF;
         int g = abgr >> 8 & 0xFF;
         int b = abgr >> 16 & 0xFF;
         double lum = (0.3 * r + 0.59 * g + 0.11 * b) / 255.0;
         double soot = 0.65 * noise(x / cell, y / cell, 1) + 0.35 * noise(x / fine, y / fine, 2);
         double v = (0.07 + 0.17 * lum) * (0.5 + 0.6 * soot);
         double rust = Math.max(0.0, soot - 0.58) * 1.8;
         double red = v * (1.0 + 0.7 * rust);
         double green = v * (1.0 + 0.22 * rust);
         double blue = v * (1.0 - 0.25 * rust);
         if (hash(x, y, 3) < 0.025) {
            double ash = 0.22 + 0.12 * hash(x, y, 4);
            blue = ash;
            green = ash;
            red = ash;
         }

         if (level < 8) {
            double at = level / 8.0;
            double edge = Math.max(0.0, Math.min(1.0, (1.0 - soot - 0.2) / 0.6));
            double c = Math.max(0.0, Math.min(1.0, (at * 1.3 - edge) / 0.3));
            c = c * c * (3.0 - 2.0 * c);
            red = r / 255.0 * (1.0 - c) + red * c;
            green = g / 255.0 * (1.0 - c) + green * c;
            blue = b / 255.0 * (1.0 - c) + blue * c;
         }

         return a << 24 | channel(blue) << 16 | channel(green) << 8 | channel(red);
      } else {
         return abgr;
      }
   }

   private static int channel(double v) {
      return Math.max(0, Math.min(255, (int)Math.round(v * 255.0)));
   }

   private static double hash(int x, int y, int seed) {
      long h = x * -7046029254386353131L ^ y * -4417276706812531889L ^ seed * 1609587929392839161L;
      h ^= h >>> 31;
      h *= 9202493588570546565L;
      h ^= h >>> 27;
      return (h >>> 11) * 1.110223E-16F;
   }

   private static double noise(double x, double y, int seed) {
      int x0 = (int)Math.floor(x);
      int y0 = (int)Math.floor(y);
      double fx = x - x0;
      double fy = y - y0;
      fx = fx * fx * (3.0 - 2.0 * fx);
      fy = fy * fy * (3.0 - 2.0 * fy);
      double a = hash(x0, y0, seed);
      double b = hash(x0 + 1, y0, seed);
      double c = hash(x0, y0 + 1, seed);
      double d = hash(x0 + 1, y0 + 1, seed);
      return (a + (b - a) * fx) * (1.0 - fy) + (c + (d - c) * fx) * fy;
   }

   public static enum Heat {
      NONE,
      FIRE,
      BLAZE,
      EMBERS;
   }
}
