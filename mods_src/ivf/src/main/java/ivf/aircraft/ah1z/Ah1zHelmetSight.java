package ivf.aircraft.ah1z;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class Ah1zHelmetSight {
   private Ah1zHelmetSight() {
   }

   public static double[] project(Quat view, Vec3 worldDirection) {
      Vec3 local = view.conjugate().rotate(worldDirection);
      return local.z() <= 1.0E-6 ? null : new double[]{-local.x() / local.z(), local.y() / local.z()};
   }

   public static double[] turretLook(Quat aircraft, double playerYaw, double playerPitch) {
      Vec3 forward = aircraft.rotate(Vec3.Z);
      double heading = -Math.toDegrees(Math.atan2(forward.x(), forward.z()));
      return new double[]{-Math.IEEEremainder(playerYaw - heading, 360.0), -playerPitch};
   }
}
