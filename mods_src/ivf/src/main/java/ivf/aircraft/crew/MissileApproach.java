package ivf.aircraft.crew;

import ivf.physics.math.Vec3;

public final class MissileApproach {
   private MissileApproach() {
   }

   public static boolean threatening(Vec3 aircraft, Vec3 aircraftVelocity, Vec3 missile, Vec3 missileVelocity, boolean targeted) {
      Vec3 r = missile.subtract(aircraft);
      Vec3 v = missileVelocity.subtract(aircraftVelocity);
      double distance = r.lengthSquared();
      if (!(distance > 9000000.0) && !(distance < 4.0) && !(v.lengthSquared() < 25.0)) {
         double approach = -r.dot(v);
         if (approach <= 0.0) {
            return false;
         } else {
            double t = approach / v.lengthSquared();
            return t > 18.0 ? false : targeted || r.add(v.multiply(t)).lengthSquared() < 1600.0;
         }
      } else {
         return false;
      }
   }
}
