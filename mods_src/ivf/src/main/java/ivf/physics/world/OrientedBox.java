package ivf.physics.world;

import ivf.physics.math.Quat;

final class OrientedBox {
   private static final double EPSILON = 1.0E-9;
   double cx;
   double cy;
   double cz;
   double hx;
   double hy;
   double hz;
   private final double[] axes = new double[9];
   private final double[] rotation = new double[9];
   private final double[] absolute = new double[9];

   void set(double cx, double cy, double cz, Quat orientation, double hx, double hy, double hz) {
      this.cx = cx;
      this.cy = cy;
      this.cz = cz;
      this.hx = hx;
      this.hy = hy;
      this.hz = hz;
      double x = orientation.x();
      double y = orientation.y();
      double z = orientation.z();
      double w = orientation.w();
      this.axes[0] = 1.0 - 2.0 * (y * y + z * z);
      this.axes[1] = 2.0 * (x * y - z * w);
      this.axes[2] = 2.0 * (x * z + y * w);
      this.axes[3] = 2.0 * (x * y + z * w);
      this.axes[4] = 1.0 - 2.0 * (x * x + z * z);
      this.axes[5] = 2.0 * (y * z - x * w);
      this.axes[6] = 2.0 * (x * z - y * w);
      this.axes[7] = 2.0 * (y * z + x * w);
      this.axes[8] = 1.0 - 2.0 * (x * x + y * y);
   }

   double boundingRadius() {
      return Math.sqrt(this.hx * this.hx + this.hy * this.hy + this.hz * this.hz);
   }

   boolean near(OrientedBox b, double margin) {
      double[] r = this.rotation;
      double[] abs = this.absolute;
      double ax = this.hx + margin;
      double ay = this.hy + margin;
      double az = this.hz + margin;
      double bx = b.hx + margin;
      double by = b.hy + margin;
      double bz = b.hz + margin;

      for (int i = 0; i < 3; i++) {
         for (int j = 0; j < 3; j++) {
            double dot = this.axes[i] * b.axes[j] + this.axes[3 + i] * b.axes[3 + j] + this.axes[6 + i] * b.axes[6 + j];
            r[3 * i + j] = dot;
            abs[3 * i + j] = Math.abs(dot) + 1.0E-9;
         }
      }

      double dx = b.cx - this.cx;
      double dy = b.cy - this.cy;
      double dz = b.cz - this.cz;
      double t0 = dx * this.axes[0] + dy * this.axes[3] + dz * this.axes[6];
      double t1 = dx * this.axes[1] + dy * this.axes[4] + dz * this.axes[7];
      double t2 = dx * this.axes[2] + dy * this.axes[5] + dz * this.axes[8];
      if (Math.abs(t0) > ax + bx * abs[0] + by * abs[1] + bz * abs[2]) {
         return false;
      } else if (Math.abs(t1) > ay + bx * abs[3] + by * abs[4] + bz * abs[5]) {
         return false;
      } else if (Math.abs(t2) > az + bx * abs[6] + by * abs[7] + bz * abs[8]) {
         return false;
      } else if (Math.abs(t0 * r[0] + t1 * r[3] + t2 * r[6]) > bx + ax * abs[0] + ay * abs[3] + az * abs[6]) {
         return false;
      } else if (Math.abs(t0 * r[1] + t1 * r[4] + t2 * r[7]) > by + ax * abs[1] + ay * abs[4] + az * abs[7]) {
         return false;
      } else if (Math.abs(t0 * r[2] + t1 * r[5] + t2 * r[8]) > bz + ax * abs[2] + ay * abs[5] + az * abs[8]) {
         return false;
      } else if (Math.abs(t2 * r[3] - t1 * r[6]) > ay * abs[6] + az * abs[3] + by * abs[2] + bz * abs[1]) {
         return false;
      } else if (Math.abs(t2 * r[4] - t1 * r[7]) > ay * abs[7] + az * abs[4] + bx * abs[2] + bz * abs[0]) {
         return false;
      } else if (Math.abs(t2 * r[5] - t1 * r[8]) > ay * abs[8] + az * abs[5] + bx * abs[1] + by * abs[0]) {
         return false;
      } else if (Math.abs(t0 * r[6] - t2 * r[0]) > ax * abs[6] + az * abs[0] + by * abs[5] + bz * abs[4]) {
         return false;
      } else if (Math.abs(t0 * r[7] - t2 * r[1]) > ax * abs[7] + az * abs[1] + bx * abs[5] + bz * abs[3]) {
         return false;
      } else if (Math.abs(t0 * r[8] - t2 * r[2]) > ax * abs[8] + az * abs[2] + bx * abs[4] + by * abs[3]) {
         return false;
      } else if (Math.abs(t1 * r[0] - t0 * r[3]) > ax * abs[3] + ay * abs[0] + by * abs[8] + bz * abs[7]) {
         return false;
      } else {
         return Math.abs(t1 * r[1] - t0 * r[4]) > ax * abs[4] + ay * abs[1] + bx * abs[8] + bz * abs[6]
            ? false
            : !(Math.abs(t1 * r[2] - t0 * r[5]) > ax * abs[5] + ay * abs[2] + bx * abs[7] + by * abs[6]);
      }
   }
}
