package ivf.humvee;

import ivf.physics.math.Vec3;

public record PressPoint(Vec3 centre, Vec3 axle, Vec3 forward, double radius, double width, double half) {
   public static final double SLACK = 0.12;
   private static final double SIDE = 0.6;
   private static final double EARLY = 0.05;

   public static PressPoint wheel(Vec3 hub, Vec3 axle, double radius, double width) {
      Vec3 a = axle.normalized();
      Vec3 f = a.cross(Vec3.Y);
      f = f.lengthSquared() > 1.0E-6 ? f.normalized() : Vec3.Z;
      return new PressPoint(hub, a, f, radius, width / 2.0, 0.0);
   }

   public boolean over(Vec3 before, Vec3 at, double size, double height) {
      Vec3 up = this.forward.cross(this.axle);
      if (up.y() < 0.0) {
         up = up.multiply(-1.0);
      }

      if (up.y() < 0.3) {
         return false;
      } else {
         Vec3 first = at.subtract(before);
         Vec3 last = at.subtract(this.centre);
         double[] when = new double[]{0.0, 1.0};
         return within(first.dot(this.axle), last.dot(this.axle), -this.width - 0.6 * size, this.width + 0.6 * size, when)
            && within(first.dot(this.forward), last.dot(this.forward), -this.half - size - 0.05, this.half + size + 0.05, when)
            && within(
               first.dot(up) + this.radius,
               last.dot(up) + this.radius,
               -height - 0.12,
               this.half > 0.0 ? Math.min(0.9, 2.0 * this.radius) : 2.0 * this.radius,
               when
            );
      }
   }

   private static boolean within(double a, double b, double low, double high, double[] when) {
      double d = b - a;
      if (!(Math.abs(d) < 1.0E-9)) {
         double in = (low - a) / d;
         double out = (high - a) / d;
         if (in > out) {
            double t = in;
            in = out;
            out = t;
         }

         when[0] = Math.max(when[0], in);
         when[1] = Math.min(when[1], out);
         return when[0] <= when[1];
      } else {
         return a >= low && a <= high && when[0] <= when[1];
      }
   }
}
