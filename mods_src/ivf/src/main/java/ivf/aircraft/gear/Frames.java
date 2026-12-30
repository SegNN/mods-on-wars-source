package ivf.aircraft.gear;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

final class Frames {
   private Frames() {
   }

   static Quat rotation(Vec3 x, Vec3 y, Vec3 z) {
      Vec3 ex = x.normalized();
      Vec3 ey = y.subtract(ex.multiply(y.dot(ex))).normalized();
      Vec3 ez = ex.cross(ey);
      if (ez.dot(z) < 0.0) {
         throw new IllegalArgumentException("Left-handed frame");
      } else {
         double m00 = ex.x();
         double m10 = ex.y();
         double m20 = ex.z();
         double m01 = ey.x();
         double m11 = ey.y();
         double m21 = ey.z();
         double m02 = ez.x();
         double m12 = ez.y();
         double m22 = ez.z();
         double trace = m00 + m11 + m22;
         double qx;
         double qy;
         double qz;
         double qw;
         if (trace > 0.0) {
            double s = Math.sqrt(trace + 1.0) * 2.0;
            qw = 0.25 * s;
            qx = (m21 - m12) / s;
            qy = (m02 - m20) / s;
            qz = (m10 - m01) / s;
         } else if (m00 > m11 && m00 > m22) {
            double s = Math.sqrt(1.0 + m00 - m11 - m22) * 2.0;
            qw = (m21 - m12) / s;
            qx = 0.25 * s;
            qy = (m01 + m10) / s;
            qz = (m02 + m20) / s;
         } else if (m11 > m22) {
            double s = Math.sqrt(1.0 + m11 - m00 - m22) * 2.0;
            qw = (m02 - m20) / s;
            qx = (m01 + m10) / s;
            qy = 0.25 * s;
            qz = (m12 + m21) / s;
         } else {
            double s = Math.sqrt(1.0 + m22 - m00 - m11) * 2.0;
            qw = (m10 - m01) / s;
            qx = (m02 + m20) / s;
            qy = (m12 + m21) / s;
            qz = 0.25 * s;
         }

         double n = Math.sqrt(qx * qx + qy * qy + qz * qz + qw * qw);
         return new Quat(qx / n, qy / n, qz / n, qw / n);
      }
   }

   static Quat alignY(Vec3 direction) {
      Vec3 d = direction.normalized();
      double dot = d.y();
      if (dot > 0.999999999999) {
         return Quat.IDENTITY;
      } else {
         return dot < -0.999999999999 ? Quat.axisAngle(Vec3.X, Math.PI) : Quat.axisAngle(Vec3.Y.cross(d).normalized(), Math.acos(dot));
      }
   }
}
