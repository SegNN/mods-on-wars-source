package ivf.physics.ballistics;

import ivf.physics.math.Vec3;

public final class DebrisImpulse {
   public static final double ENERGY_FRACTION = 0.35;
   public static final double MAX_ADDED_SPEED = 14.0;
   public static final double MAX_SPIN = 18.0;

   private DebrisImpulse() {
   }

   public static Vec3 impulse(double joules, double massKg, Vec3 direction) {
      if (Double.isFinite(joules) && !(joules < 0.0) && Double.isFinite(massKg) && !(massKg <= 0.0) && direction != null) {
         if (joules != 0.0 && !(direction.lengthSquared() < 1.0E-12)) {
            double speed = Math.min(14.0, Math.sqrt(0.7 * joules / massKg));
            return direction.normalized().multiply(massKg * speed);
         } else {
            return Vec3.ZERO;
         }
      } else {
         throw new IllegalArgumentException("Debris impulse");
      }
   }

   public static Vec3 applicationPoint(Vec3 center, Vec3 hit) {
      Vec3 lever = hit.subtract(center);
      double length = lever.length();
      return center.add(lever.multiply(length > 0.3 ? 0.3 / length : 1.0));
   }
}
