package ivf.forge.client;

import ivf.physics.math.Vec3;

public final class ChaseMath {
   private ChaseMath() {
   }

   public static double smoothAngle(double current, double target, double fraction, boolean snap) {
      if (!snap && !Double.isNaN(current)) {
         double d = target - current;
         d -= Math.floor((d + Math.PI) / (Math.PI * 2)) * 2.0 * Math.PI;
         return current + d * Math.max(0.0, Math.min(1.0, fraction));
      } else {
         return target;
      }
   }

   public static Vec3 trailing(Vec3 offset, Vec3 step, Vec3 led, double dt, double tau) {
      double k = Math.exp(-dt / tau);
      return offset.multiply(k).add(led.multiply(dt).subtract(step).multiply(tau / dt * -Math.expm1(-dt / tau)));
   }

   public static double trailing(double offset, double step, double dt, double tau) {
      return offset * Math.exp(-dt / tau) - step * tau / dt * -Math.expm1(-dt / tau);
   }

   public static double distance(double vehicleLength, double kmh) {
      return Math.max(5.6, 0.7 * vehicleLength + 2.6) + Math.min(0.5, Math.max(0.0, kmh) * 0.006);
   }
}
