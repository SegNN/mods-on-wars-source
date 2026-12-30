package ivf.physics.math;

public record Vec3(double x, double y, double z) {
   public static final Vec3 ZERO = new Vec3(0.0, 0.0, 0.0);
   public static final Vec3 X = new Vec3(1.0, 0.0, 0.0);
   public static final Vec3 Y = new Vec3(0.0, 1.0, 0.0);
   public static final Vec3 Z = new Vec3(0.0, 0.0, 1.0);

   public Vec3(double x, double y, double z) {
      if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
         this.x = x;
         this.y = y;
         this.z = z;
      } else {
         throw new IllegalArgumentException("Vector components must be finite");
      }
   }

   public Vec3 add(Vec3 b) {
      return new Vec3(this.x + b.x, this.y + b.y, this.z + b.z);
   }

   public Vec3 subtract(Vec3 b) {
      return new Vec3(this.x - b.x, this.y - b.y, this.z - b.z);
   }

   public Vec3 multiply(double s) {
      return new Vec3(this.x * s, this.y * s, this.z * s);
   }

   public double dot(Vec3 b) {
      return this.x * b.x + this.y * b.y + this.z * b.z;
   }

   public Vec3 cross(Vec3 b) {
      return new Vec3(this.y * b.z - this.z * b.y, this.z * b.x - this.x * b.z, this.x * b.y - this.y * b.x);
   }

   public double length() {
      double squared = this.x * this.x + this.y * this.y + this.z * this.z;
      return squared < 1.0E300 && squared > 1.0E-300 ? Math.sqrt(squared) : (squared == 0.0 ? 0.0 : Math.hypot(Math.hypot(this.x, this.y), this.z));
   }

   public double lengthSquared() {
      return this.dot(this);
   }

   public Vec3 normalized() {
      double length = this.length();
      if (!(length > 1.0E-15)) {
         throw new IllegalArgumentException("Zero direction");
      } else {
         return this.multiply(1.0 / length);
      }
   }

   public Vec3 lerp(Vec3 b, double alpha) {
      return this.multiply(1.0 - alpha).add(b.multiply(alpha));
   }
}
