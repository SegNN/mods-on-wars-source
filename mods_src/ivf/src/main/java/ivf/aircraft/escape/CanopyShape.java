package ivf.aircraft.escape;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class CanopyShape {
   public static final int GORES = 24;
   public static final int RINGS = 10;
   public static final double LINE_LENGTH = 7.0;
   public static final double RISER = 0.55;
   public static final double GORE_LENGTH = K36Ejection.NOMINAL_DIAMETER / 2.0 - 0.35;
   public static final double FULL_RADIUS = K36Ejection.NOMINAL_DIAMETER / 3.0;
   public static final double PACKED_RADIUS = 0.22;
   public static final double VENT = 0.12;
   public static final double SKIRT = Math.toRadians(100.0);
   public static final double SCALLOP = 0.05;
   public static final double RISER_PULL = 0.9;
   private final double stretch;
   private final double fill;
   private final double radial;
   private final double axial;
   private final double centre;
   private final double drop;
   private final Quat lean;

   public CanopyShape(double deploy) {
      this(deploy, 1.0);
   }

   public CanopyShape(double deploy, double reach) {
      this(deploy, reach, 0.0, 0.0);
   }

   public CanopyShape(double deploy, double reach, double pullX, double pullZ) {
      this.stretch = Math.max(0.0, Math.min(1.0, deploy));
      this.fill = Math.max(0.0, Math.min(1.0, deploy - 1.0));
      this.radial = 0.22 + (FULL_RADIUS - 0.22) * this.fill;
      this.axial = axialFor(this.radial) * this.stretch;
      double rs = this.radius(SKIRT, 0.0);
      double lines = 7.0 * this.stretch * Math.max(0.1, Math.min(1.0, reach));
      double skirt = Math.sqrt(Math.max(0.0, lines * lines - rs * rs));
      this.centre = skirt - this.axial * Math.cos(SKIRT);
      double pull = Math.min(1.0, Math.hypot(pullX, pullZ));
      this.drop = 0.9 * pull * this.fill;
      this.lean = this.drop > 1.0E-9 && rs > 1.0E-6
         ? Quat.axisAngle(new Vec3(pullZ, 0.0, -pullX).multiply(1.0 / Math.hypot(pullX, pullZ)), Math.atan(this.drop / (2.0 * rs)))
         : Quat.IDENTITY;
   }

   private Vec3 pulled(Vec3 p) {
      if (this.drop <= 1.0E-9) {
         return p;
      } else {
         Vec3 m = new Vec3(0.0, this.centre, 0.0);
         return m.add(this.lean.rotate(p.subtract(m))).add(new Vec3(0.0, -this.drop / 2.0, 0.0));
      }
   }

   public double fill() {
      return this.fill;
   }

   public double stretch() {
      return this.stretch;
   }

   public static double angle(int ring) {
      return 0.12 + (SKIRT - 0.12) * ring / 10.0;
   }

   private double radius(double theta, double across) {
      double mouth = 1.0 - (1.0 - this.fill) * 0.6 * smooth((theta - (SKIRT - 0.7)) / 0.7);
      return this.radial * Math.sin(theta) * mouth * (1.0 + 0.05 * this.fill * Math.sin(Math.PI * across)) * Math.max(this.stretch, 0.3);
   }

   public Vec3 point(double gore, int ring) {
      double theta = angle(ring);
      double across = gore - Math.floor(gore);
      double r = this.radius(theta, across);
      double phi = (Math.PI * 2) * gore / 24.0;
      return this.pulled(new Vec3(r * Math.cos(phi), this.centre + this.axial * Math.cos(theta), r * Math.sin(phi)));
   }

   public Vec3 skirt(int line) {
      return this.point(line, 10);
   }

   public Vec3 crown() {
      return this.pulled(new Vec3(0.0, this.centre + this.axial * Math.cos(0.12), 0.0));
   }

   public Vec3 middle() {
      return this.pulled(new Vec3(0.0, this.centre, 0.0));
   }

   public double drop() {
      return this.drop;
   }

   public double goreLength() {
      return arc(this.radial, this.axial);
   }

   private static double arc(double a, double b) {
      int n = 48;
      double h = (SKIRT - 0.12) / n;
      double sum = 0.0;

      for (int i = 0; i < n; i++) {
         double t = 0.12 + (i + 0.5) * h;
         sum += Math.hypot(a * Math.cos(t), b * Math.sin(t)) * h;
      }

      return sum;
   }

   private static double axialFor(double a) {
      double lo = 0.0;
      double hi = 2.0 * GORE_LENGTH;

      for (int i = 0; i < 40; i++) {
         double mid = (lo + hi) / 2.0;
         if (arc(a, mid) < GORE_LENGTH) {
            lo = mid;
         } else {
            hi = mid;
         }
      }

      return (lo + hi) / 2.0;
   }

   private static double smooth(double x) {
      x = Math.max(0.0, Math.min(1.0, x));
      return x * x * (3.0 - 2.0 * x);
   }
}
