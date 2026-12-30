package ivf.aircraft.ah1z;

import java.util.Locale;

public final class Ah1zHmd {
   public static final double METRES_PER_FOOT = 0.3048;
   public static final double METRES_PER_SECOND_PER_KNOT = 0.5144444444444445;

   private Ah1zHmd() {
   }

   public static double knots(double metresPerSecond) {
      return metresPerSecond / 0.5144444444444445;
   }

   public static double feet(double metres) {
      return metres / 0.3048;
   }

   public static double feetPerMinute(double metresPerSecond) {
      return feet(metresPerSecond) * 60.0;
   }

   public static String heading(double degrees) {
      return String.format(Locale.ROOT, "%03d", Math.floorMod(Math.round(degrees), 360));
   }

   public static String number(double value) {
      return Double.isFinite(value) ? Long.toString(Math.round(value)) : "---";
   }

   public static String radar(double metres, double maximum) {
      return Double.isFinite(metres) && metres >= 0.0 && metres <= maximum ? number(feet(metres)) : "---";
   }

   public static String climb(double metresPerSecond) {
      long v = Math.round(feetPerMinute(metresPerSecond) / 50.0) * 50L;
      return v == 0L ? "0" : (v > 0L ? "+" : "") + v;
   }

   public static boolean hover(boolean previous, double metresPerSecond) {
      return knots(metresPerSecond) < (previous ? 25 : 20);
   }

   public static double[] edge(double x, double y, double halfWidth, double halfHeight) {
      double scale = Math.max(Math.abs(x) / halfWidth, Math.abs(y) / halfHeight);
      return scale > 1.0 ? new double[]{x / scale, y / scale} : new double[]{x, y};
   }
}
