package ivf.aircraft.airfield;

public final class Windsock {
   public static final int STRIPES = 5;
   public static final double KNOTS_PER_STRIPE = 3.0;
   public static final double FULL_KNOTS = 15.0;
   public static final double LIMP = Math.toRadians(80.0);
   public static final double SAG = Math.toRadians(6.0);

   private Windsock() {
   }

   public static double fill(int stripe, double knots) {
      return clamp((knots - 3.0 * stripe) / 3.0);
   }

   public static double extension(double knots) {
      return clamp(knots / 15.0);
   }

   public static double hang(int stripe, double knots) {
      double f = fill(stripe, knots);
      return (1.0 - f) * LIMP + f * SAG * Math.max(0.0, 1.0 - knots / 20.0);
   }

   public static double round(int stripe, double knots) {
      return 0.35 + 0.65 * fill(stripe, knots);
   }

   public static double approach(double value, double target, double tau, double dt) {
      return value + (target - value) * (1.0 - Math.exp(-dt / tau));
   }

   public static double approachAngle(double value, double target, double tau, double dt) {
      double d = Math.IEEEremainder(target - value, Math.PI * 2);
      return value + d * (1.0 - Math.exp(-dt / tau));
   }

   private static double clamp(double v) {
      return Math.max(0.0, Math.min(1.0, v));
   }
}
