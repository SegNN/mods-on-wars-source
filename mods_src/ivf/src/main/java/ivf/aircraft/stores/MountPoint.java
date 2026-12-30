package ivf.aircraft.stores;

import ivf.aircraft.AirframeMounts;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public record MountPoint(BodyHandle carrier, Vec3 local, Quat axes) {
   public static MountPoint of(AirframeMounts airframe, Vec3 vehiclePoint) {
      BodyHandle body = airframe.carrier(vehiclePoint);
      BodyState state = airframe.world().state(body);
      Vec3 origin = airframe.toWorld(vehiclePoint);
      Vec3 ex = airframe.toWorld(vehiclePoint.add(Vec3.X)).subtract(origin);
      Vec3 ey = airframe.toWorld(vehiclePoint.add(Vec3.Y)).subtract(origin);
      Quat toLocal = state.rotation().conjugate();
      return new MountPoint(body, toLocal.rotate(origin.subtract(state.position())), fromAxes(toLocal.rotate(ex), toLocal.rotate(ey)));
   }

   public Vec3 offset(Vec3 vehicleOffset) {
      return this.local.add(this.axes.rotate(vehicleOffset));
   }

   static Quat fromAxes(Vec3 x, Vec3 y) {
      x = x.normalized();
      Vec3 z = x.cross(y).normalized();
      y = z.cross(x);
      double m00 = x.x();
      double m10 = x.y();
      double m20 = x.z();
      double m01 = y.x();
      double m11 = y.y();
      double m21 = y.z();
      double m02 = z.x();
      double m12 = z.y();
      double m22 = z.z();
      double trace = m00 + m11 + m22;
      if (trace > 0.0) {
         double s = Math.sqrt(trace + 1.0) * 2.0;
         return new Quat((m21 - m12) / s, (m02 - m20) / s, (m10 - m01) / s, 0.25 * s);
      } else if (m00 > m11 && m00 > m22) {
         double s = Math.sqrt(1.0 + m00 - m11 - m22) * 2.0;
         return new Quat(0.25 * s, (m01 + m10) / s, (m02 + m20) / s, (m21 - m12) / s);
      } else if (m11 > m22) {
         double s = Math.sqrt(1.0 + m11 - m00 - m22) * 2.0;
         return new Quat((m01 + m10) / s, 0.25 * s, (m12 + m21) / s, (m02 - m20) / s);
      } else {
         double s = Math.sqrt(1.0 + m22 - m00 - m11) * 2.0;
         return new Quat((m02 + m20) / s, (m12 + m21) / s, 0.25 * s, (m10 - m01) / s);
      }
   }
}
