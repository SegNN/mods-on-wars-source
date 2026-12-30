package ivf.physics.math;

public record Mat3(double xx, double xy, double xz, double yx, double yy, double yz, double zx, double zy, double zz) {
   public static final Mat3 ZERO = diagonal(0.0, 0.0, 0.0);

   public Mat3(double xx, double xy, double xz, double yx, double yy, double yz, double zx, double zy, double zz) {
      for (double v : new double[]{xx, xy, xz, yx, yy, yz, zx, zy, zz}) {
         if (!Double.isFinite(v)) {
            throw new IllegalArgumentException("Non-finite matrix");
         }
      }

      this.xx = xx;
      this.xy = xy;
      this.xz = xz;
      this.yx = yx;
      this.yy = yy;
      this.yz = yz;
      this.zx = zx;
      this.zy = zy;
      this.zz = zz;
   }

   public static Mat3 diagonal(double x, double y, double z) {
      return new Mat3(x, 0.0, 0.0, 0.0, y, 0.0, 0.0, 0.0, z);
   }

   public static Mat3 outer(Vec3 a, Vec3 b) {
      return new Mat3(a.x() * b.x(), a.x() * b.y(), a.x() * b.z(), a.y() * b.x(), a.y() * b.y(), a.y() * b.z(), a.z() * b.x(), a.z() * b.y(), a.z() * b.z());
   }

   public Mat3 add(Mat3 b) {
      return new Mat3(
         this.xx + b.xx, this.xy + b.xy, this.xz + b.xz, this.yx + b.yx, this.yy + b.yy, this.yz + b.yz, this.zx + b.zx, this.zy + b.zy, this.zz + b.zz
      );
   }

   public Mat3 multiply(double s) {
      return new Mat3(this.xx * s, this.xy * s, this.xz * s, this.yx * s, this.yy * s, this.yz * s, this.zx * s, this.zy * s, this.zz * s);
   }

   public Vec3 multiply(Vec3 v) {
      return new Vec3(
         this.xx * v.x() + this.xy * v.y() + this.xz * v.z(),
         this.yx * v.x() + this.yy * v.y() + this.yz * v.z(),
         this.zx * v.x() + this.zy * v.y() + this.zz * v.z()
      );
   }

   public Mat3 multiply(Mat3 b) {
      Vec3 a = this.multiply(new Vec3(b.xx, b.yx, b.zx));
      Vec3 c = this.multiply(new Vec3(b.xy, b.yy, b.zy));
      Vec3 d = this.multiply(new Vec3(b.xz, b.yz, b.zz));
      return new Mat3(a.x(), c.x(), d.x(), a.y(), c.y(), d.y(), a.z(), c.z(), d.z());
   }

   public Mat3 transpose() {
      return new Mat3(this.xx, this.yx, this.zx, this.xy, this.yy, this.zy, this.xz, this.yz, this.zz);
   }

   public double trace() {
      return this.xx + this.yy + this.zz;
   }

   public double determinant() {
      return this.xx * (this.yy * this.zz - this.yz * this.zy)
         - this.xy * (this.yx * this.zz - this.yz * this.zx)
         + this.xz * (this.yx * this.zy - this.yy * this.zx);
   }

   public Mat3 inverse() {
      double d = this.determinant();
      if (Double.isFinite(d) && d != 0.0) {
         return new Mat3(
               this.yy * this.zz - this.yz * this.zy,
               this.xz * this.zy - this.xy * this.zz,
               this.xy * this.yz - this.xz * this.yy,
               this.yz * this.zx - this.yx * this.zz,
               this.xx * this.zz - this.xz * this.zx,
               this.xz * this.yx - this.xx * this.yz,
               this.yx * this.zy - this.yy * this.zx,
               this.xy * this.zx - this.xx * this.zy,
               this.xx * this.yy - this.xy * this.yx
            )
            .multiply(1.0 / d);
      } else {
         throw new IllegalArgumentException("Singular tensor");
      }
   }

   public Mat3 rotated(Quat q) {
      Mat3 r = q.matrix();
      return r.multiply(this).multiply(r.transpose());
   }

   public void requireInertia() {
      double scale = Math.max(Math.max(Math.abs(this.xx), Math.abs(this.yy)), Math.abs(this.zz));
      double tolerance = Math.max(1.0E-14, scale * 1.0E-10);
      if (!(Math.abs(this.xy - this.yx) > tolerance)
         && !(Math.abs(this.xz - this.zx) > tolerance)
         && !(Math.abs(this.yz - this.zy) > tolerance)
         && !(this.xx <= 0.0)
         && !(this.xx * this.yy - this.xy * this.yx <= 0.0)
         && !(this.determinant() <= 0.0)) {
         Mat3 c = diagonal(this.trace() / 2.0, this.trace() / 2.0, this.trace() / 2.0).add(this.multiply(-1.0));
         if (c.xx < -tolerance
            || c.yy < -tolerance
            || c.zz < -tolerance
            || c.xx * c.yy - c.xy * c.yx < -tolerance * scale
            || c.xx * c.zz - c.xz * c.zx < -tolerance * scale
            || c.yy * c.zz - c.yz * c.zy < -tolerance * scale
            || c.determinant() < -tolerance * scale * scale) {
            throw new IllegalArgumentException("Inertia is not physically realizable");
         }
      } else {
         throw new IllegalArgumentException("Inertia must be symmetric positive definite");
      }
   }
}
