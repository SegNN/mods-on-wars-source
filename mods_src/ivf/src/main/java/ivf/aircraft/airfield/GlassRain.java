package ivf.aircraft.airfield;

public final class GlassRain {
   public static final double G = 9.81;
   public static final double WATER = 1000.0;
   public static final double AIR = 1.225;
   public static final double DRAG = 0.5;
   public static final double BOUNDARY = 0.5;
   public static final double CRITICAL_RADIUS = 0.0015;
   public static final double RUN_DRAG = 150.0;
   public static final double TEAR = 150.0;
   public static final double IMPACTS = 60.0;
   public static final double STORM_IMPACTS = 1.5;
   public static final double FALL = 7.0;
   public static final double DRY = 1.6E-5;

   private GlassRain() {
   }

   public static double air(double v, double r) {
      double u = 0.5 * v;
      return 0.6125 * u * u * 0.5 * Math.PI * r * r / (4188.790204786391 * r * r * r);
   }

   public static double grip(double r) {
      double k = 0.0015 / Math.max(1.0E-5, r);
      return 9.81 * k * k;
   }

   public static double run(double a, double r) {
      return Math.max(0.0, a - grip(r)) / 150.0;
   }

   public static double tear(double a) {
      return a <= 150.0 ? 0.0 : 4.0 * (a / 150.0 - 1.0) + 2.0;
   }

   public static double impacts(double nx, double ny, double nz, double vx, double vy, double vz, double rain, double storm) {
      double ux = -vx;
      double uy = -7.0 - vy;
      double uz = -vz;
      double into = -(nx * ux + ny * uy + nz * uz);
      return into <= 0.0 ? 0.0 : 60.0 * rain * (1.0 + 0.5 * storm) * into / 7.0;
   }

   public static double dry(double v) {
      return 1.6E-5 * (1.0 + v / 30.0);
   }

   public static double merge(double r1, double r2) {
      return Math.cbrt(r1 * r1 * r1 + r2 * r2 * r2);
   }
}
