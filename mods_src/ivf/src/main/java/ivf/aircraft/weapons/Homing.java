package ivf.aircraft.weapons;

import ivf.physics.math.Vec3;

public final class Homing {
   private Homing() {
   }

   public static Vec3 turn(Vec3 velocity, Vec3 toTarget, double maxAngle) {
      double speed = velocity.length();
      double range = toTarget.length();
      if (!(speed < 1.0E-9) && !(range < 1.0E-9) && maxAngle > 0.0) {
         Vec3 u = velocity.multiply(1.0 / speed);
         Vec3 l = toTarget.multiply(1.0 / range);
         double cos = Math.max(-1.0, Math.min(1.0, u.dot(l)));
         double angle = Math.acos(cos);
         if (angle <= maxAngle) {
            return l.multiply(speed);
         } else {
            Vec3 across = l.subtract(u.multiply(cos));
            double a = across.length();
            if (a < 1.0E-12) {
               across = Math.abs(u.y()) < 0.9 ? u.cross(Vec3.Y) : u.cross(Vec3.X);
               a = across.length();
            }

            Vec3 side = across.multiply(1.0 / a);
            return u.multiply(Math.cos(maxAngle)).add(side.multiply(Math.sin(maxAngle))).multiply(speed);
         }
      } else {
         return velocity;
      }
   }

   public static double offAngle(Vec3 velocity, Vec3 toTarget) {
      double s = velocity.length();
      double r = toTarget.length();
      return !(s < 1.0E-9) && !(r < 1.0E-9) ? Math.acos(Math.max(-1.0, Math.min(1.0, velocity.dot(toTarget) / (s * r)))) : 0.0;
   }

   public static Vec3 lead(Vec3 position, double speed, Vec3 target, Vec3 targetVelocity, double maxLead) {
      if (targetVelocity == null) {
         return target;
      } else {
         Vec3 line = target.subtract(position);
         double range = line.length();
         if (range < 1.0E-9) {
            return target;
         } else {
            double closing = Math.max(0.1 * speed, speed - targetVelocity.dot(line.multiply(1.0 / range)));
            double t = Math.min(maxLead, range / Math.max(1.0E-6, closing));
            return target.add(targetVelocity.multiply(t));
         }
      }
   }

   public static boolean inCone(Vec3 origin, Vec3 axis, Vec3 target, double halfAngle, double range) {
      Vec3 line = target.subtract(origin);
      double d = line.length();
      if (d < 1.0E-9) {
         return true;
      } else {
         return d > range ? false : offAngle(axis, line) <= halfAngle;
      }
   }
}
