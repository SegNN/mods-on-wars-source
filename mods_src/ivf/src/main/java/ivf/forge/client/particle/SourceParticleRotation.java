package ivf.forge.client.particle;

import ivf.physics.math.Quat;

final class SourceParticleRotation {
   double x;
   double y;
   double z;
   double w;

   void set(double x, double y, double z, double w) {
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

   void facing(double vx, double vy, double vz) {
      if (vx * vx + vy * vy + vz * vz < 1.0E-16) {
         this.set(0.0, 0.0, 0.0, 1.0);
      } else {
         double yaw = Math.atan2(vx, vz);
         double pitch = -Math.atan2(vy, Math.hypot(vx, vz));
         double sy = Math.sin(yaw / 2.0);
         double sx = Math.sin(pitch / 2.0);
         this.set(0.0 * sy, sy, 0.0 * sy, Math.cos(yaw / 2.0));
         double ax = this.x;
         double ay = this.y;
         double az = this.z;
         double aw = this.w;
         this.set(sx, 0.0 * sx, 0.0 * sx, Math.cos(pitch / 2.0));
         this.set(
            aw * this.x + ax * this.w + ay * this.z - az * this.y,
            aw * this.y - ax * this.z + ay * this.w + az * this.x,
            aw * this.z + ax * this.y - ay * this.x + az * this.w,
            aw * this.w - ax * this.x - ay * this.y - az * this.z
         );
      }
   }

   void slerp(Quat a, Quat b, double partial) {
      double dot = a.x() * b.x() + a.y() * b.y() + a.z() * b.z() + a.w() * b.w();
      double sign = dot < 0.0 ? -1.0 : 1.0;
      dot = Math.min(1.0, Math.abs(dot));
      double wa;
      double wb;
      if (dot > 0.9995) {
         wa = 1.0 - partial;
         wb = partial;
      } else {
         double angle = Math.acos(dot);
         wa = Math.sin((1.0 - partial) * angle) / Math.sin(angle);
         wb = Math.sin(partial * angle) / Math.sin(angle);
      }

      wb *= sign;
      this.set(wa * a.x() + wb * b.x(), wa * a.y() + wb * b.y(), wa * a.z() + wb * b.z(), wa * a.w() + wb * b.w());
   }

   void multiply(Quat b) {
      this.set(
         this.w * b.x() + this.x * b.w() + this.y * b.z() - this.z * b.y(),
         this.w * b.y() - this.x * b.z() + this.y * b.w() + this.z * b.x(),
         this.w * b.z() + this.x * b.y() - this.y * b.x() + this.z * b.w(),
         this.w * b.w() - this.x * b.x() - this.y * b.y() - this.z * b.z()
      );
   }
}
