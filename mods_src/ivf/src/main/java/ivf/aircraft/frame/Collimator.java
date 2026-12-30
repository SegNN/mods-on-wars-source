package ivf.aircraft.frame;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.List;

public final class Collimator {
   public static final Vec3 NECK = new Vec3(0.0, 0.1, 0.09);
   private final String carrier;
   private final List<Vec3> glass;
   private final Vec3 forward;
   private final Vec3 up;
   private final Vec3 right;
   private final Vec3 eye;
   private final Vec3 designEye;
   private final Vec3 normal;
   private final Vec3 centre;
   private final int colour;

   public Collimator(String carrier, List<Vec3> glass, Vec3 boresight, Vec3 eye, Vec3 designEye, int colour) {
      if (glass.size() < 3) {
         throw new IllegalArgumentException("a glass needs three corners");
      } else {
         this.carrier = carrier;
         this.glass = List.copyOf(glass);
         this.eye = eye;
         this.designEye = designEye;
         this.colour = colour & 16777215;
         this.forward = boresight.normalized();
         this.up = Vec3.Y.subtract(this.forward.multiply(this.forward.y())).normalized();
         this.right = this.forward.cross(this.up);
         Vec3 n = glass.get(1).subtract(glass.get(0)).cross(glass.get(2).subtract(glass.get(0))).normalized();
         this.normal = n.dot(this.forward) > 0.0 ? n.multiply(-1.0) : n;
         Vec3 c = Vec3.ZERO;

         for (Vec3 p : glass) {
            c = c.add(p);
         }

         this.centre = c.multiply(1.0 / glass.size());
      }
   }

   public String carrier() {
      return this.carrier;
   }

   public List<Vec3> glass() {
      return this.glass;
   }

   public Vec3 boresight() {
      return this.forward;
   }

   public Vec3 up() {
      return this.up;
   }

   public Vec3 right() {
      return this.right;
   }

   public Vec3 eye() {
      return this.eye;
   }

   public Vec3 designEye() {
      return this.designEye;
   }

   public Vec3 normal() {
      return this.normal;
   }

   public Vec3 centre() {
      return this.centre;
   }

   public int colour() {
      return this.colour;
   }

   public Vec3 direction(double az, double el) {
      double a = az * 0.001;
      double e = el * 0.001;
      double c = Math.cos(e);
      return this.forward.multiply(c * Math.cos(a)).add(this.right.multiply(c * Math.sin(a))).add(this.up.multiply(Math.sin(e)));
   }

   public double[] angles(Vec3 direction) {
      double f = direction.dot(this.forward);
      double r = direction.dot(this.right);
      double u = direction.dot(this.up);
      return new double[]{Math.atan2(r, f) * 1000.0, Math.atan2(u, Math.hypot(f, r)) * 1000.0};
   }

   public double[] tangent(Vec3 direction) {
      double f = direction.dot(this.forward);
      return f <= 1.0E-9 ? null : new double[]{direction.dot(this.right) / f * 1000.0, direction.dot(this.up) / f * 1000.0};
   }

   public Vec3 fromTangent(double x, double y) {
      return this.forward.add(this.right.multiply(x * 0.001)).add(this.up.multiply(y * 0.001));
   }

   public double[][] outline(Vec3 from) {
      double[][] out = new double[this.glass.size()][];

      for (int i = 0; i < out.length; i++) {
         out[i] = this.tangent(this.glass.get(i).subtract(from));
         if (out[i] == null) {
            return null;
         }
      }

      return out;
   }

   public Vec3 onGlass(Vec3 from, Vec3 direction) {
      double d = direction.dot(this.normal);
      if (Math.abs(d) < 1.0E-9) {
         return null;
      } else {
         double s = this.glass.get(0).subtract(from).dot(this.normal) / d;
         return s <= 0.0 ? null : from.add(direction.multiply(s));
      }
   }

   public Vec3 head(double yawDegrees, double pitchDegrees) {
      Quat turn = Quat.axisAngle(Vec3.Y, -Math.toRadians(yawDegrees)).multiply(Quat.axisAngle(Vec3.X, Math.toRadians(pitchDegrees)));
      return this.eye.subtract(NECK).add(turn.rotate(NECK));
   }

   public Vec3 eye(double yawDegrees, double pitchDegrees, double lean) {
      return this.head(yawDegrees, pitchDegrees).add(this.designEye.subtract(this.eye).multiply(lean));
   }

   public double[] lookAtGlass(Vec3 from) {
      Vec3 d = this.centre.subtract(from);
      return new double[]{Math.toDegrees(Math.atan2(-d.x(), d.z())), Math.toDegrees(-Math.atan2(d.y(), Math.hypot(d.x(), d.z())))};
   }

   public double fillFov(double fill, double aspect) {
      double[] look = this.lookAtGlass(this.designEye);
      Quat view = Quat.axisAngle(Vec3.Y, -Math.toRadians(look[0])).multiply(Quat.axisAngle(Vec3.X, Math.toRadians(look[1])));
      Quat inverse = view.conjugate();
      double w = 0.0;
      double h = 0.0;

      for (Vec3 p : this.glass) {
         Vec3 d = inverse.rotate(p.subtract(this.designEye));
         if (!(d.z() <= 0.0)) {
            w = Math.max(w, Math.abs(d.x() / d.z()));
            h = Math.max(h, Math.abs(d.y() / d.z()));
         }
      }

      return Math.toDegrees(2.0 * Math.atan(Math.max(h, w / aspect) / fill));
   }

   public static boolean inside(double[][] polygon, double x, double y) {
      double sign = 0.0;

      for (int i = 0; i < polygon.length; i++) {
         double[] a = polygon[i];
         double[] b = polygon[(i + 1) % polygon.length];
         double c = (b[0] - a[0]) * (y - a[1]) - (b[1] - a[1]) * (x - a[0]);
         if (c != 0.0) {
            if (sign == 0.0) {
               sign = Math.signum(c);
            } else if (Math.signum(c) != sign) {
               return false;
            }
         }
      }

      return true;
   }

   public static double[] clip(double[][] polygon, double ax, double ay, double bx, double by) {
      double area = 0.0;

      for (int i = 0; i < polygon.length; i++) {
         double[] p = polygon[i];
         double[] q = polygon[(i + 1) % polygon.length];
         area += p[0] * q[1] - q[0] * p[1];
      }

      double turn = Math.signum(area);
      if (turn == 0.0) {
         return null;
      } else {
         double t0 = 0.0;
         double t1 = 1.0;
         double dx = bx - ax;
         double dy = by - ay;

         for (int i = 0; i < polygon.length; i++) {
            double[] p = polygon[i];
            double[] q = polygon[(i + 1) % polygon.length];
            double nx = -(q[1] - p[1]) * turn;
            double ny = (q[0] - p[0]) * turn;
            double num = nx * (ax - p[0]) + ny * (ay - p[1]);
            double den = nx * dx + ny * dy;
            if (den == 0.0) {
               if (num < 0.0) {
                  return null;
               }
            } else {
               double t = -num / den;
               if (den > 0.0) {
                  t0 = Math.max(t0, t);
               } else {
                  t1 = Math.min(t1, t);
               }

               if (t0 > t1) {
                  return null;
               }
            }
         }

         return new double[]{t0, t1};
      }
   }
}
