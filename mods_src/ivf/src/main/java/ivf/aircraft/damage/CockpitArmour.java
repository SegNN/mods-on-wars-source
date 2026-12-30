package ivf.aircraft.damage;

import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.math.Vec3;

public final class CockpitArmour {
   public static final double STEEL_MM = 18.0;
   public static final double FRAGMENT_MM = 2.0;

   private CockpitArmour() {
   }

   public static double share(ArmorBallistics.Projectile projectile, double speed) {
      if (projectile != null && speed > 0.0 && Double.isFinite(speed)) {
         Vec3 velocity = new Vec3(0.0, 0.0, -speed);
         ArmorBallistics.Result result = ArmorBallistics.hit(
            projectile,
            velocity,
            Vec3.ZERO,
            Vec3.Z,
            ArmorBallistics.Material.STEEL,
            18.0,
            projectile.kind() == ArmorBallistics.Kind.HEAT ? projectile.penetrationMm() : 0.0
         );
         if (result.outcome() != ArmorBallistics.Outcome.PENETRATE) {
            return 0.0;
         } else {
            return projectile.kind() == ArmorBallistics.Kind.HEAT
               ? 1.0
               : Math.max(0.0, Math.min(1.0, projectile.energy(result.velocity().length()) / projectile.energy(speed)));
         }
      } else {
         return 0.0;
      }
   }

   public static double blastShare() {
      return Math.exp(-9.0);
   }
}
