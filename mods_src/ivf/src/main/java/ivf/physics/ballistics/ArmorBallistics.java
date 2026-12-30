package ivf.physics.ballistics;

import ivf.physics.math.Vec3;
import java.util.Objects;

public final class ArmorBallistics {
   private static boolean positive(double n) {
      return Double.isFinite(n) && n > 0.0;
   }

   private ArmorBallistics() {
   }

   public static ArmorBallistics.Result hit(
      ArmorBallistics.Projectile projectile,
      Vec3 velocity,
      Vec3 surfaceVelocity,
      Vec3 outwardNormal,
      ArmorBallistics.Material material,
      double thicknessMm,
      double remainingHeatMm
   ) {
      Objects.requireNonNull(projectile);
      Objects.requireNonNull(material);
      if (Double.isFinite(thicknessMm) && !(thicknessMm < 0.0) && Double.isFinite(remainingHeatMm) && !(remainingHeatMm < 0.0)) {
         Vec3 relative = velocity.subtract(surfaceVelocity);
         double speed = relative.length();
         if (speed < 1.0E-6) {
            return new ArmorBallistics.Result(ArmorBallistics.Outcome.STOP, surfaceVelocity, 0.0, remainingHeatMm, 0.0);
         } else {
            Vec3 normal = outwardNormal.normalized();
            Vec3 direction = relative.multiply(1.0 / speed);
            double cosine = Math.abs(direction.dot(normal));
            double energy = projectile.energy(speed);
            double effective = thicknessMm * material.resistance / Math.max(0.025, cosine);
            if (projectile.kind() == ArmorBallistics.Kind.EXPLOSIVE) {
               return new ArmorBallistics.Result(ArmorBallistics.Outcome.STOP, surfaceVelocity, energy, 0.0, effective);
            } else if (thicknessMm == 0.0) {
               return new ArmorBallistics.Result(ArmorBallistics.Outcome.PENETRATE, velocity, 0.0, remainingHeatMm, 0.0);
            } else if (projectile.kind() == ArmorBallistics.Kind.HEAT) {
               double remainder = Math.max(0.0, remainingHeatMm - effective);
               double spent = energy * Math.min(1.0, effective / Math.max(1.0, remainingHeatMm));
               return new ArmorBallistics.Result(
                  remainder > 1.0E-6 ? ArmorBallistics.Outcome.PENETRATE : ArmorBallistics.Outcome.STOP,
                  remainder > 1.0E-6 ? velocity : surfaceVelocity,
                  spent,
                  remainder,
                  effective
               );
            } else {
               double potential = projectile.penetrationMm() * speed * speed / (projectile.referenceSpeed() * projectile.referenceSpeed());
               if (cosine < material.ricochetCosine && potential < effective) {
                  Vec3 reflected = relative.subtract(normal.multiply(2.0 * relative.dot(normal))).multiply(Math.sqrt(material.retainedEnergy));
                  return new ArmorBallistics.Result(
                     ArmorBallistics.Outcome.RICOCHET, reflected.add(surfaceVelocity), energy * (1.0 - material.retainedEnergy), 0.0, effective
                  );
               } else {
                  double cost = projectile.energy(projectile.referenceSpeed()) * effective / projectile.penetrationMm();
                  return energy <= cost + 1.0E-6
                     ? new ArmorBallistics.Result(ArmorBallistics.Outcome.STOP, surfaceVelocity, energy, 0.0, effective)
                     : new ArmorBallistics.Result(
                        ArmorBallistics.Outcome.PENETRATE,
                        direction.multiply(Math.sqrt(2.0 * (energy - cost) / projectile.massKg())).add(surfaceVelocity),
                        cost,
                        0.0,
                        effective
                     );
               }
            }
         }
      } else {
         throw new IllegalArgumentException("Ballistic layer");
      }
   }

   public static enum Kind {
      KINETIC,
      HEAT,
      EXPLOSIVE;
   }

   public static enum Material {
      STEEL(1.0, 0.28, 0.58),
      ALUMINUM(0.48, 0.18, 0.4),
      GLASS(0.1, 0.0, 0.0),
      RUBBER(0.025, 0.0, 0.0),
      WOOD(0.1, 0.0, 0.0),
      STONE(0.75, 0.2, 0.32),
      SOIL(0.05, 0.0, 0.0);

      public final double resistance;
      public final double ricochetCosine;
      public final double retainedEnergy;

      private Material(double resistance, double ricochetCosine, double retainedEnergy) {
         this.resistance = resistance;
         this.ricochetCosine = ricochetCosine;
         this.retainedEnergy = retainedEnergy;
      }
   }

   public static enum Outcome {
      STOP,
      PENETRATE,
      RICOCHET;
   }

   public record Projectile(double massKg, double diameterMm, double referenceSpeed, double penetrationMm, ArmorBallistics.Kind kind) {
      public Projectile(double massKg, double diameterMm, double referenceSpeed, double penetrationMm, ArmorBallistics.Kind kind) {
         Objects.requireNonNull(kind);
         if (ArmorBallistics.positive(massKg)
            && ArmorBallistics.positive(diameterMm)
            && ArmorBallistics.positive(referenceSpeed)
            && ArmorBallistics.positive(penetrationMm)) {
            this.massKg = massKg;
            this.diameterMm = diameterMm;
            this.referenceSpeed = referenceSpeed;
            this.penetrationMm = penetrationMm;
            this.kind = kind;
         } else {
            throw new IllegalArgumentException("Ballistic projectile units");
         }
      }

      public double energy(double speed) {
         return 0.5 * this.massKg * speed * speed;
      }
   }

   public record Result(ArmorBallistics.Outcome outcome, Vec3 velocity, double depositedJoules, double remainingPenetrationMm, double effectiveThicknessMm) {
   }
}
