package ivf.aircraft.gear;

import ivf.aircraft.Su25Points;
import ivf.physics.math.Vec3;
import java.util.List;

public final class Su25Gear {
   public static final double MAIN_TRAVEL = 0.4;
   public static final double NOSE_TRAVEL = 0.34;
   private static final double STATIC_LEVER = Math.toRadians(25.0);
   private static final double STATIC_SHARE = 0.6;
   private static final double MAIN_LEVER = 0.55;
   private static final double NOSE_LEVER = 0.45;
   public static final double MODEL_SCALE = 1.27;
   public static final double REAL_WHEELBASE = 3.57;
   public static final Vec3 MAIN_SHIFT = new Vec3(0.0, 0.0, -0.82);
   public static final Vec3 PIVOT_LEFT = new Vec3(1.44507, 0.30672, -1.26478).add(MAIN_SHIFT);
   public static final Vec3 PIVOT_RIGHT = new Vec3(-1.44507, 0.30672, -1.26478).add(MAIN_SHIFT);
   public static final Vec3 PIVOT_NOSE = new Vec3(0.0, 0.68004, 3.65246);
   private static final Vec3 WHEEL_LEFT = new Vec3(
         (Su25Points.MAIN_WHEEL_LEFT.x() - Su25Points.MAIN_WHEEL_RIGHT.x()) / 2.0, Su25Points.MAIN_WHEEL_LEFT.y(), Su25Points.MAIN_WHEEL_LEFT.z()
      )
      .add(MAIN_SHIFT);
   public static final OleoStrut MAIN_OLEO = new OleoStrut(0.0095, 0.25, 5250000.0, 0.3, 1.4E7, 0.12, 40000.0, 600000.0, 40000.0, 0.05, 500.0);
   public static final OleoStrut NOSE_OLEO = new OleoStrut(0.00376, 0.21, 4000000.0, 0.215, 1.4E7, 0.08, 15000.0, 225000.0, 15000.0, 0.05, 250.0);
   public static final GearLegSpec MAIN_LEFT = main("main_left", 1, WHEEL_LEFT, PIVOT_LEFT);
   public static final GearLegSpec MAIN_RIGHT = main("main_right", -1, new Vec3(-WHEEL_LEFT.x(), WHEEL_LEFT.y(), WHEEL_LEFT.z()), PIVOT_RIGHT);
   public static final GearLegSpec NOSE = nose();
   public static final double MAIN_BRAKE = 8000.0;

   private Su25Gear() {
   }

   public static List<GearLegSpec> legs() {
      return List.of(MAIN_LEFT, MAIN_RIGHT, NOSE);
   }

   public static double mass() {
      return legs().stream().mapToDouble(l -> l.strutMass() + l.forkMass() + l.leverMass() + l.wheelMass() + l.mudguardMass()).sum();
   }

   private static GearLegSpec main(String name, int side, Vec3 wheel, Vec3 pivot) {
      double sinExtended = Math.sin(STATIC_LEVER) + 0.4363636363636363;
      double extended = Math.asin(sinExtended);
      double compressed = Math.asin(sinExtended - 0.7272727272727273);
      Vec3 lever = new Vec3(wheel.x() - side * 0.3, wheel.y() + 0.55 * Math.sin(STATIC_LEVER), wheel.z() + 0.55 * Math.cos(STATIC_LEVER));
      Su25Gear.Retraction retraction = Su25Gear.Retraction.forward(side, pivot, lever);
      return new GearLegSpec(
         name,
         side,
         pivot,
         retraction.axis(),
         retraction.angle(),
         null,
         lever,
         wheel,
         STATIC_LEVER,
         extended,
         compressed,
         MAIN_OLEO,
         0.42,
         0.18,
         1500000.0,
         8000.0,
         0.13,
         110.0,
         0.0,
         40.0,
         130.0,
         0.0,
         0.0,
         8000.0,
         0.2,
         300000.0,
         40000.0,
         25000.0
      );
   }

   private static GearLegSpec nose() {
      Vec3 wheel = Su25Points.NOSE_WHEEL;
      double sinExtended = Math.sin(STATIC_LEVER) + 0.45333333333333337;
      double extended = Math.asin(sinExtended);
      double compressed = Math.asin(sinExtended - 0.7555555555555555);
      Vec3 lever = new Vec3(wheel.x(), wheel.y() + 0.45 * Math.sin(STATIC_LEVER), wheel.z() + 0.45 * Math.cos(STATIC_LEVER));
      Vec3 collar = lever.add(PIVOT_NOSE.subtract(lever).normalized().multiply(0.35));
      return new GearLegSpec(
         "nose",
         0,
         PIVOT_NOSE,
         Vec3.X,
         Math.toRadians(90.0),
         collar,
         lever,
         wheel,
         STATIC_LEVER,
         extended,
         compressed,
         NOSE_OLEO,
         0.4,
         0.1,
         450000.0,
         2500.0,
         0.09,
         40.0,
         15.0,
         15.0,
         35.0,
         15.0,
         Math.toRadians(30.0),
         0.0,
         0.15,
         100000.0,
         15000.0,
         8000.0
      );
   }

   public static double steeringAngle(double pedal) {
      double p = Math.min(1.0, Math.abs(pedal));
      double first = Math.toRadians(6.5);
      double full = Math.toRadians(30.0);
      double angle;
      if (p <= 0.3333333333333333) {
         angle = first * p * 3.0;
      } else {
         double u = (p - 0.3333333333333333) / 0.6666666666666666;
         double slope = first * 3.0 * 0.6666666666666666;
         double endSlope = 2.5 * (full - first);
         double h00 = 2.0 * u * u * u - 3.0 * u * u + 1.0;
         double h10 = u * u * u - 2.0 * u * u + u;
         double h01 = -2.0 * u * u * u + 3.0 * u * u;
         double h11 = u * u * u - u * u;
         angle = h00 * first + h10 * slope + h01 * full + h11 * endSlope;
      }

      return Math.copySign(angle, pedal);
   }

   record Retraction(Vec3 axis, double angle) {
      static Su25Gear.Retraction forward(int side, Vec3 pivot, Vec3 leverPivot) {
         Vec3 d0 = leverPivot.subtract(pivot).normalized();
         Vec3 a0 = orthogonal(new Vec3(side, 0.0, 0.0), d0);
         Vec3 d1 = new Vec3(-0.25 * side, 0.12, 1.0).normalized();
         Su25Gear.Retraction best = null;

         for (int sign : new int[]{1, -1}) {
            Vec3 a1 = orthogonal(new Vec3(0.0, sign, 0.0), d1);
            Su25Gear.Retraction r = between(d0, a0, d1, a1);
            if (best == null || r.angle() < best.angle()) {
               best = r;
            }
         }

         return new Su25Gear.Retraction(best.axis(), best.angle() + Math.toRadians(12.0));
      }

      private static Vec3 orthogonal(Vec3 v, Vec3 to) {
         return v.subtract(to.multiply(v.dot(to))).normalized();
      }

      private static Su25Gear.Retraction between(Vec3 d0, Vec3 a0, Vec3 d1, Vec3 a1) {
         Vec3 c0 = d0.cross(a0);
         Vec3 c1 = d1.cross(a1);
         double[][] m = new double[3][3];
         Vec3[] f0 = new Vec3[]{d0, a0, c0};
         Vec3[] f1 = new Vec3[]{d1, a1, c1};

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
         Vec3 axis = new Vec3(m[2][1] - m[1][2], m[0][2] - m[2][0], m[1][0] - m[0][1]).normalized();
         return new Su25Gear.Retraction(axis, angle);
      }

      private static double get(Vec3 v, int i) {
         return i == 0 ? v.x() : (i == 1 ? v.y() : v.z());
      }
   }
}
