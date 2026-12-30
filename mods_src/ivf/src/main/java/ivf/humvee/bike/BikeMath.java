package ivf.humvee.bike;

public final class BikeMath {
   public static final double G = 9.80665;

   private BikeMath() {
   }

   public static double smoothstep(double x) {
      x = Math.max(0.0, Math.min(1.0, x));
      return x * x * (3.0 - 2.0 * x);
   }

   public static double clamp(double x, double limit) {
      return Math.max(-limit, Math.min(limit, x));
   }

   public static double leanForSteer(double speed, double groundSteer, double wheelbase) {
      return -Math.atan(speed * speed * Math.tan(groundSteer) / (wheelbase * 9.80665));
   }

   public static double steerForLean(double speed, double lean, double wheelbase, double lock) {
      double v2 = Math.max(speed * speed, 1.0E-6);
      return clamp(Math.atan(wheelbase * 9.80665 * Math.tan(-lean) / v2), lock);
   }

   public static double leanForAcceleration(double a) {
      return -Math.atan(a / 9.80665);
   }

   public static double maxLean(double speed, double lock, double wheelbase, double maxLean) {
      return Math.min(maxLean, Math.abs(leanForSteer(speed, lock, wheelbase)));
   }

   public static double knuckleForGround(double groundSteer, double lean) {
      return Math.atan(Math.tan(groundSteer) * Math.cos(lean));
   }

   public static double groundForKnuckle(double knuckle, double lean) {
      return Math.atan(Math.tan(knuckle) / Math.max(Math.cos(lean), 0.05));
   }

   public static double tippingAcceleration(double lean, double a) {
      return 9.80665 * Math.sin(lean) + a * Math.cos(lean);
   }

   public static double headingForFork(double delta, double rake) {
      double c = Math.cos(rake);
      double s = Math.sin(rake);
      return Math.atan2(c * Math.sin(delta), c * c * Math.cos(delta) + s * s);
   }

   public static double forkForHeading(double heading, double rake) {
      double d = heading / Math.cos(rake);

      for (int i = 0; i < 8; i++) {
         double f = headingForFork(d, rake) - heading;
         double h = 1.0E-6;
         double slope = (headingForFork(d + h, rake) - headingForFork(d - h, rake)) / (2.0 * h);
         if (Math.abs(slope) < 1.0E-9) {
            break;
         }

         double next = d - f / slope;
         if (Math.abs(next - d) < 1.0E-12) {
            d = next;
            break;
         }

         d = next;
      }

      return d;
   }

   public static double swingArmAngle(double dy, double dz, double travel) {
      double length = Math.hypot(dy, dz);
      return Math.asin(clamp((dy + travel) / length, 1.0)) - Math.asin(clamp(dy / length, 1.0));
   }
}
