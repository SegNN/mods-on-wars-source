package ivf.physics.vehicle;

public final class WaterDrag {
   public static final double DENSITY = 1000.0;
   public static final boolean STALLS = false;
   public static final double MAX_DECEL = 7.0;
   public static final double MAX_FRONT_DEPTH = 2.0;

   public static double limit(double force, double mass, double speed, double dt) {
      return Math.min(Math.min(force, mass * 7.0), 0.9 * mass * speed / dt);
   }

   private WaterDrag() {
   }

   public static double wetShare(double depth, double wheelRadius) {
      return Math.max(0.0, Math.min(1.0, depth / (2.0 * wheelRadius)));
   }

   public static double force(WaterDrag.Kind kind, double width, double depth, double speed, double mass, double wheelRadius) {
      if (depth > 0.0 && speed > 0.0) {
         double front = 500.0 * kind.cd * width * Math.min(depth, 2.0) * speed * speed;
         double churn = kind.rolling * mass * 9.80665 * wetShare(depth, wheelRadius) * speed / (speed + 0.3);
         return front + churn;
      } else {
         return 0.0;
      }
   }

   public static double steeringFactor(double depth, double wheelRadius) {
      return 1.0 - 0.4 * wetShare(depth, wheelRadius);
   }

   public static double stallDepth(WaterDrag.Kind kind, double wheelRadius) {
      return kind.stallRadii * wheelRadius;
   }

   public static enum Kind {
      WHEELED(1.2, 0.06, 1.8),
      AMPHIBIOUS(0.5, 0.03, 3.2),
      TRACKED(0.8, 0.05, Double.POSITIVE_INFINITY),
      BIKE(1.0, 0.06, 1.2);

      public final double cd;
      public final double rolling;
      public final double stallRadii;

      private Kind(double cd, double rolling, double stallRadii) {
         this.cd = cd;
         this.rolling = rolling;
         this.stallRadii = stallRadii;
      }
   }
}
