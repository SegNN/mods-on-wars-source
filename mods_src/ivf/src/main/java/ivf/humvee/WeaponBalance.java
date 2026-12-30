package ivf.humvee;

import ivf.physics.ballistics.ArmorBallistics;

public final class WeaponBalance {
   private WeaponBalance() {
   }

   public static float body(ArmorBallistics.Projectile p) {
      if (p.kind() == ArmorBallistics.Kind.HEAT) {
         return (float)Math.max(40.0, p.diameterMm());
      } else if (p.massKg() > 1.0) {
         return p.kind() == ArmorBallistics.Kind.EXPLOSIVE ? 240.0F : 200.0F;
      } else {
         double d = p.diameterMm();
         return d >= 30.0 ? 90.0F : (d >= 25.0 ? 75.0F : (d >= 20.0 ? 60.0F : (d >= 14.0 ? 45.0F : (d >= 10.0 ? 30.0F : 8.0F))));
      }
   }

   public static double energyShare(ArmorBallistics.Projectile p, double speed) {
      return Double.isFinite(speed) && !(speed <= 0.0) ? Math.min(1.5, p.energy(speed) / p.energy(p.referenceSpeed())) : 0.0;
   }

   public static float body(ArmorBallistics.Projectile p, double speed) {
      return (float)(body(p) * energyShare(p, speed));
   }

   public static float aircraft(ArmorBallistics.Projectile p, double speed) {
      double d = p.diameterMm();
      double points = p.kind() == ArmorBallistics.Kind.HEAT
         ? Math.max(60.0, d)
         : (p.massKg() > 1.0 ? 240.0 : (d >= 30.0 ? 55.0 : (d >= 25.0 ? 45.0 : (d >= 20.0 ? 35.0 : (d >= 14.0 ? 20.0 : (d >= 10.0 ? 12.0 : 3.0))))));
      return (float)(points * (p.kind() == ArmorBallistics.Kind.HEAT ? 1.0 : energyShare(p, speed)));
   }

   public static double kineticHull(ArmorBallistics.Projectile p, double retainedJoules) {
      if (Double.isFinite(retainedJoules) && !(retainedJoules <= 0.0)) {
         double d = p.diameterMm();
         double points = p.massKg() > 1.0
            ? 900.0
            : (d >= 30.0 ? 320.0 : (d >= 25.0 ? 240.0 : (d >= 20.0 ? 180.0 : (d >= 14.0 ? 90.0 : (d >= 10.0 ? 40.0 : 3.0)))));
         return points * Math.min(1.5, retainedJoules / p.energy(p.referenceSpeed()));
      } else {
         return 0.0;
      }
   }

   public static double moduleShare(ArmorBallistics.Projectile p, double speed) {
      return calibreShare(p, speed, 0.6, 0.4, 0.12, 0.05);
   }

   public static double wheelShare(ArmorBallistics.Projectile p, double speed) {
      return calibreShare(p, speed, 0.2, 0.12, 0.05, 0.02);
   }

   public static double trackShare(ArmorBallistics.Projectile p, double speed) {
      return calibreShare(p, speed, 0.08, 0.04, 0.01, 0.0);
   }

   private static double calibreShare(ArmorBallistics.Projectile p, double speed, double kpvt, double hmg, double rifle, double small) {
      if (p.kind() == ArmorBallistics.Kind.KINETIC && !(p.massKg() > 1.0) && !(p.diameterMm() >= 20.0)) {
         double d = p.diameterMm();
         return (d >= 14.0 ? kpvt : (d >= 10.0 ? hmg : (d >= 7.0 ? rifle : small))) * energyShare(p, speed);
      } else {
         return Double.NaN;
      }
   }

   public static double burstInside(ArmorBallistics.Projectile p) {
      return p.massKg() > 1.0 ? 600.0 : (p.diameterMm() >= 30.0 ? 120.0 : (p.diameterMm() >= 25.0 ? 100.0 : 80.0));
   }

   public static double blastBreach(double partJoules) {
      return 0.5 * Math.cbrt(Math.max(0.0, partJoules));
   }
}
