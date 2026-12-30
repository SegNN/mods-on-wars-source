package ivf.aircraft.airfield;

public final class Papi {
   public static final double[] SETTINGS = new double[]{
      Math.toRadians(2.5), Math.toRadians(2.8333333333333335), Math.toRadians(3.1666666666666665), Math.toRadians(3.5)
   };
   public static final String[] LABELS = new String[]{"2°30′", "2°50′", "3°10′", "3°30′"};
   public static final double SLOPE = Math.toRadians(3.0);
   public static final double TRANSITION = Math.toRadians(0.05);
   public static final double AZIMUTH = Math.toRadians(10.0);
   public static final double AZIMUTH_FADE = Math.toRadians(15.0);
   public static final double BOTTOM = Math.toRadians(-1.0);
   public static final double TOP = Math.toRadians(10.0);

   private Papi() {
   }

   public static double elevation(double lampX, double lampY, double lampZ, double eyeX, double eyeY, double eyeZ) {
      return Math.atan2(eyeY - lampY, Math.hypot(eyeX - lampX, eyeZ - lampZ));
   }

   public static double white(double elevation, double setting) {
      double s = (elevation - setting) / TRANSITION + 0.5;
      return Math.max(0.0, Math.min(1.0, s));
   }

   public static double whites(double elevation) {
      double n = 0.0;

      for (double s : SETTINGS) {
         n += white(elevation, s);
      }

      return n;
   }

   public static double coverage(double azimuth, double elevation) {
      double a = Math.abs(azimuth);
      double h = a <= AZIMUTH ? 1.0 : (a >= AZIMUTH_FADE ? 0.0 : 1.0 - (a - AZIMUTH) / (AZIMUTH_FADE - AZIMUTH));
      double v = elevation < BOTTOM ? 0.0 : (elevation > TOP ? Math.max(0.0, 1.0 - (elevation - TOP) / Math.toRadians(3.0)) : 1.0);
      return h * v;
   }

   public static int next(int setting) {
      return (setting + 1) % SETTINGS.length;
   }

   public static int besides(int neighbour, boolean awayFromRunway) {
      return Math.max(0, Math.min(3, neighbour + (awayFromRunway ? -1 : 1)));
   }
}
