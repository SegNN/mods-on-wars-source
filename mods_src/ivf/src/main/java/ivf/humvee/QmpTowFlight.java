package ivf.humvee;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class QmpTowFlight {
   public static final double SLOWER = 1.2;
   public static final int ACCELERATION_DELAY = 3;
   public static final int ACCELERATION_TICKS = 32;
   public static final int BURN_TICKS = 108;
   public static final int LIFETIME_TICKS = 348;
   public static final double LAUNCH_SPEED = 54.16666666666667;
   public static final double MAX_SPEED = 233.33333333333334;
   public static final double TURN_DEGREES = 1.6;
   public static final double CAST_RANGE = 2048.0;
   public static final double FALLBACK_RANGE = 1024.0;
   private final double acceleration;
   private Quat orientation;

   public QmpTowFlight(Vec3 launchVelocity, Quat launchOrientation) {
      this.acceleration = (233.33333333333334 - launchVelocity.length()) / 32.0;
      this.orientation = launchOrientation;
   }

   public Vec3 step(int age, Vec3 velocity, Vec3 position, Vec3 target) {
      if (age >= 3 && age - 3 < 32) {
         velocity = velocity.add(this.orientation.rotate(Vec3.Z).multiply(this.acceleration));
      }

      if (age >= 3 && target != null && target.subtract(position).lengthSquared() > 1.0E-12) {
         Vec3 relative = this.orientation.conjugate().rotate(target.subtract(position).normalized());
         double yaw = limit(Math.toDegrees(Math.atan2(relative.x(), relative.z())));
         double pitch = limit(-Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, relative.y())))));
         this.orientation = this.orientation.multiply(Quat.axisAngle(Vec3.Y, Math.toRadians(yaw))).multiply(Quat.axisAngle(Vec3.X, Math.toRadians(pitch)));
         Vec3 turned = this.orientation.rotate(Vec3.Z).multiply(velocity.length());
         velocity = age > 108 ? new Vec3(turned.x(), velocity.y(), turned.z()) : turned;
      }

      if (age > 3) {
         this.orientation = facing(velocity);
      }

      return velocity;
   }

   public static Quat facing(Vec3 direction) {
      Vec3 d = direction.normalized();
      return Quat.axisAngle(Vec3.Y, Math.atan2(d.x(), d.z())).multiply(Quat.axisAngle(Vec3.X, -Math.asin(Math.max(-1.0, Math.min(1.0, d.y())))));
   }

   private static double limit(double angle) {
      return Math.max(-1.6, Math.min(1.6, angle));
   }
}
