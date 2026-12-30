package ivf.aircraft.f16;

import ivf.aircraft.gear.GearLegSpec;
import ivf.aircraft.gear.OleoStrut;
import ivf.physics.math.Vec3;
import java.util.List;

public final class F16Gear {
   public static final double MAIN_TRAVEL = 0.25;
   public static final double NOSE_TRAVEL = 0.2;
   private static final double STATIC_SHARE = 0.55;
   private static final double MAIN_LINK = 0.6;
   private static final double NOSE_LINK = 0.3;
   private static final double AXLE_STUB = 0.15;
   public static final OleoStrut MAIN_OLEO = new OleoStrut(0.0085, 0.25, 3600000.0, 0.32, 1.1E7, 0.05, 45000.0, 675000.0, 45000.0, 0.05, 500.0);
   public static final OleoStrut NOSE_OLEO = new OleoStrut(0.003, 0.2, 2200000.0, 0.24, 8000000.0, 0.06, 12000.0, 180000.0, 12000.0, 0.05, 250.0);
   public static final double MAIN_BRAKE = 10000.0;
   public static final double NWS_LIMIT = Math.toRadians(32.0);
   public static final Vec3 PIVOT_LEFT = F16Points.MAIN_STRUT_TOP_LEFT;
   public static final Vec3 PIVOT_RIGHT = F16Points.MAIN_STRUT_TOP_RIGHT;
   public static final Vec3 PIVOT_NOSE = F16Points.NOSE_STRUT_TOP;
   public static final Vec3 WHEEL_LEFT = F16Points.MAIN_WHEEL_LEFT;
   public static final Vec3 WHEEL_RIGHT = F16Points.MAIN_WHEEL_RIGHT;
   public static final Vec3 WHEEL_NOSE = new Vec3(0.0, F16Points.NOSE_WHEEL.y(), F16Points.NOSE_WHEEL.z());
   public static final GearLegSpec MAIN_LEFT = main("main_left", 1, WHEEL_LEFT, PIVOT_LEFT);
   public static final GearLegSpec MAIN_RIGHT = main("main_right", -1, WHEEL_RIGHT, PIVOT_RIGHT);
   public static final GearLegSpec NOSE = nose();

   private F16Gear() {
   }

   public static List<GearLegSpec> legs() {
      return List.of(MAIN_LEFT, MAIN_RIGHT, NOSE);
   }

   public static double mass() {
      return legs().stream().mapToDouble(l -> l.strutMass() + l.forkMass() + l.leverMass() + l.wheelMass() + l.mudguardMass()).sum();
   }

   private static GearLegSpec main(String name, int side, Vec3 wheel, Vec3 pivot) {
      double sinExtended = 0.22916666666666669;
      double extended = Math.asin(sinExtended);
      double compressed = Math.asin(sinExtended - 0.4166666666666667);
      Vec3 link = new Vec3(wheel.x() - side * 0.15, wheel.y(), wheel.z() + 0.6);
      F16Gear.Retraction r = F16Gear.Retraction.of(pivot, link, new Vec3(side, 0.0, 0.0), new Vec3(-0.3 * side, -0.31, 1.0), Vec3.Y);
      return new GearLegSpec(
         name,
         side,
         pivot,
         r.axis(),
         r.angle(),
         null,
         link,
         wheel,
         0.0,
         extended,
         compressed,
         MAIN_OLEO,
         0.388,
         0.135,
         1800000.0,
         9000.0,
         0.14,
         70.0,
         0.0,
         20.0,
         65.0,
         0.0,
         0.0,
         10000.0,
         0.18,
         300000.0,
         40000.0,
         25000.0
      );
   }

   private static GearLegSpec nose() {
      Vec3 wheel = WHEEL_NOSE;
      double sinExtended = 0.36666666666666675;
      double extended = Math.asin(sinExtended);
      double compressed = Math.asin(sinExtended - 0.6666666666666667);
      Vec3 link = new Vec3(0.0, wheel.y(), wheel.z() + 0.3);
      Vec3 collar = link.add(PIVOT_NOSE.subtract(link).normalized().multiply(0.35));
      F16Gear.Retraction r = F16Gear.Retraction.of(PIVOT_NOSE, link, Vec3.X, new Vec3(0.27, -0.15, -1.0), Vec3.Y);
      return new GearLegSpec(
         "nose",
         0,
         PIVOT_NOSE,
         r.axis(),
         r.angle(),
         collar,
         link,
         wheel,
         0.0,
         extended,
         compressed,
         NOSE_OLEO,
         0.25,
         0.088,
         930000.0,
         3000.0,
         0.1,
         25.0,
         8.0,
         6.0,
         13.0,
         0.0,
         NWS_LIMIT,
         0.0,
         0.1,
         100000.0,
         15000.0,
         6000.0
      );
   }

   public static double steeringAngle(double pedal) {
      return Math.max(-1.0, Math.min(1.0, pedal)) * NWS_LIMIT;
   }

   record Retraction(Vec3 axis, double angle) {
      static F16Gear.Retraction of(Vec3 pivot, Vec3 bottom, Vec3 axle, Vec3 stowedDirection, Vec3 stowedAxle) {
         Vec3 d0 = bottom.subtract(pivot).normalized();
         Vec3 a0 = orthogonal(axle, d0);
         Vec3 d1 = stowedDirection.normalized();
         return between(d0, a0, d1, orthogonal(stowedAxle, d1));
      }

      private static Vec3 orthogonal(Vec3 v, Vec3 to) {
         return v.subtract(to.multiply(v.dot(to))).normalized();
      }

      private static F16Gear.Retraction between(Vec3 d0, Vec3 a0, Vec3 d1, Vec3 a1) {
         Vec3[] f0 = new Vec3[]{d0, a0, d0.cross(a0)};
         Vec3[] f1 = new Vec3[]{d1, a1, d1.cross(a1)};
         double[][] m = new double[3][3];

         for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
               double s = 0.0;

               for (int k = 0; k < 3; k++) {
                  s += get(f1[k], r) * get(f0[k], c);
               }

               m[r][c] = s;
            }
         }

         double angle = Math.acos(Math.max(-1.0, Math.min(1.0, (m[0][0] + m[1][1] + m[2][2] - 1.0) / 2.0)));
         return new F16Gear.Retraction(new Vec3(m[2][1] - m[1][2], m[0][2] - m[2][0], m[1][0] - m[0][1]).normalized(), angle);
      }

      private static double get(Vec3 v, int i) {
         return i == 0 ? v.x() : (i == 1 ? v.y() : v.z());
      }
   }
}
