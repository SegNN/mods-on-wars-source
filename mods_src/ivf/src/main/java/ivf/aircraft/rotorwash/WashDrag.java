package ivf.aircraft.rotorwash;

public final class WashDrag {
   public static final double DT = 0.05;
   public static final double GROUND_GRIP = 15.0;
   public static final double LIVING_DRIFT = 3.0;
   public static final double LIVING_ACCEL = 20.0;
   private static final double LIVING_FILL = 0.65;
   private static final double LIVING_CD = 1.0;
   private static final double LIVING_DENSITY = 130.0;
   public static final WashDrag.Body ITEM = new WashDrag.Body(0.06, 0.25, 1.0, 60.0, Double.POSITIVE_INFINITY);
   public static final WashDrag.Body ORB = new WashDrag.Body(0.02, 0.05, 1.0, 60.0, Double.POSITIVE_INFINITY);
   public static final WashDrag.Body ARROW = new WashDrag.Body(0.006, 0.03, 1.0, 80.0, Double.POSITIVE_INFINITY);
   public static final WashDrag.Body BLOCK = new WashDrag.Body(0.96, 1600.0, 1.0, 10.0, Double.POSITIVE_INFINITY);
   public static final WashDrag.Body PLAYER = living(0.6, 1.8);

   public static WashDrag.Body boat(int passengers) {
      return new WashDrag.Body(0.55, 60 + 75 * Math.max(0, passengers), 1.0, 6.0, Double.POSITIVE_INFINITY);
   }

   public static WashDrag.Body living(double width, double height) {
      double w = Math.max(0.1, width);
      double h = Math.max(0.1, height);
      return new WashDrag.Body(0.65 * w * h, Math.max(0.3, Math.min(3000.0, 130.0 * w * w * h)), 15.0, 20.0, 3.0);
   }

   public static void step(WashDrag.Body body, double wx, double wy, double wz, double vx, double vy, double vz, double density, boolean grounded, double[] dv) {
      dv[0] = dv[1] = dv[2] = 0.0;
      double rx = wx - vx;
      double ry = wy - vy;
      double rz = wz - vz;
      double u = Math.sqrt(rx * rx + ry * ry + rz * rz);
      if (!(u < 1.0E-6) && density > 0.0) {
         double k = 0.5 * density * body.dragArea() * u / body.mass() * (grounded ? body.grip() : 1.0);
         double ax = k * rx;
         double ay = k * ry;
         double az = k * rz;
         if (grounded && ay < 0.0) {
            ay = 0.0;
         }

         double a = Math.sqrt(ax * ax + ay * ay + az * az);
         if (a > body.maxAccel()) {
            double s = body.maxAccel() / a;
            ax *= s;
            ay *= s;
            az *= s;
         }

         double dx = ax * 0.05;
         double dy = ay * 0.05;
         double dz = az * 0.05;
         double wind = Math.sqrt(wx * wx + wz * wz);
         if (wind > 1.0E-6 && body.maxDrift() < Double.POSITIVE_INFINITY) {
            double ux = wx / wind;
            double uz = wz / wind;
            double along = vx * ux + vz * uz;
            double gain = dx * ux + dz * uz;
            double room = Math.max(0.0, body.maxDrift() - along);
            if (gain > room) {
               dx -= (gain - room) * ux;
               dz -= (gain - room) * uz;
            }
         }

         dv[0] = dx;
         dv[1] = dy;
         dv[2] = dz;
      }
   }

   public record Body(double dragArea, double mass, double grip, double maxAccel, double maxDrift) {
      public Body(double dragArea, double mass, double grip, double maxAccel, double maxDrift) {
         if (dragArea >= 0.0 && mass > 0.0 && grip >= 1.0 && maxAccel > 0.0 && maxDrift > 0.0) {
            this.dragArea = dragArea;
            this.mass = mass;
            this.grip = grip;
            this.maxAccel = maxAccel;
            this.maxDrift = maxDrift;
         } else {
            throw new IllegalArgumentException("Wash body");
         }
      }
   }
}
