package ivf.physics.math;

public record Quat(double x, double y, double z, double w) {
   public static final Quat IDENTITY = new Quat(0.0, 0.0, 0.0, 1.0);

   public Quat(double x, double y, double z, double w) {
      double squared = x * x + y * y + z * z + w * w;
      if (!(squared > 1.0E-30) || !(squared < 1.0E30)) {
         double norm = Math.hypot(Math.hypot(x, y), Math.hypot(z, w));
         if (!Double.isFinite(norm) || norm < 1.0E-15) {
            throw new IllegalArgumentException("Invalid quaternion");
         }

         x /= norm;
         y /= norm;
         z /= norm;
         w /= norm;
      } else if (squared != 1.0) {
         double inverse = 1.0 / Math.sqrt(squared);
         x *= inverse;
         y *= inverse;
         z *= inverse;
         w *= inverse;
      }

      this.x = x;
      this.y = y;
      this.z = z;
      this.w = w;
   }

   public static Quat axisAngle(Vec3 axis, double radians) {
      if (!Double.isFinite(radians)) {
         throw new IllegalArgumentException("Invalid angle");
      } else {
         Vec3 a = axis.normalized();
         double s = Math.sin(radians / 2.0);
         return new Quat(a.x() * s, a.y() * s, a.z() * s, Math.cos(radians / 2.0));
      }
   }

   public Quat multiply(Quat b) {
      return new Quat(
         this.w * b.x + this.x * b.w + this.y * b.z - this.z * b.y,
         this.w * b.y - this.x * b.z + this.y * b.w + this.z * b.x,
         this.w * b.z + this.x * b.y - this.y * b.x + this.z * b.w,
         this.w * b.w - this.x * b.x - this.y * b.y - this.z * b.z
      );
   }

   public Quat conjugate() {
      return new Quat(-this.x, -this.y, -this.z, this.w);
   }

   public Vec3 rotate(Vec3 v) {
      double vx = v.x();
      double vy = v.y();
      double vz = v.z();
      double tx = (this.y * vz - this.z * vy) * 2.0;
      double ty = (this.z * vx - this.x * vz) * 2.0;
      double tz = (this.x * vy - this.y * vx) * 2.0;
      return new Vec3(
         vx + tx * this.w + (this.y * tz - this.z * ty), vy + ty * this.w + (this.z * tx - this.x * tz), vz + tz * this.w + (this.x * ty - this.y * tx)
      );
   }

   public Quat slerp(Quat b, double alpha) {
      if (Double.isFinite(alpha) && !(alpha < 0.0) && !(alpha > 1.0)) {
         double dot = this.x * b.x + this.y * b.y + this.z * b.z + this.w * b.w;
         double sign = dot < 0.0 ? -1.0 : 1.0;
         dot = Math.min(1.0, Math.abs(dot));
         double aWeight;
         double bWeight;
         if (dot > 0.9995) {
            aWeight = 1.0 - alpha;
            bWeight = alpha;
         } else {
            double angle = Math.acos(dot);
            aWeight = Math.sin((1.0 - alpha) * angle) / Math.sin(angle);
            bWeight = Math.sin(alpha * angle) / Math.sin(angle);
         }

         bWeight *= sign;
         return new Quat(aWeight * this.x + bWeight * b.x, aWeight * this.y + bWeight * b.y, aWeight * this.z + bWeight * b.z, aWeight * this.w + bWeight * b.w);
      } else {
         throw new IllegalArgumentException("alpha outside [0,1]");
      }
   }

   public Mat3 matrix() {
      return new Mat3(
         1.0 - 2.0 * (this.y * this.y + this.z * this.z),
         2.0 * (this.x * this.y - this.z * this.w),
         2.0 * (this.x * this.z + this.y * this.w),
         2.0 * (this.x * this.y + this.z * this.w),
         1.0 - 2.0 * (this.x * this.x + this.z * this.z),
         2.0 * (this.y * this.z - this.x * this.w),
         2.0 * (this.x * this.z - this.y * this.w),
         2.0 * (this.y * this.z + this.x * this.w),
         1.0 - 2.0 * (this.x * this.x + this.y * this.y)
      );
   }
}
