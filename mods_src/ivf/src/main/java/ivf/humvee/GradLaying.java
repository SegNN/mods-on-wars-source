package ivf.humvee;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class GradLaying {
   public double yaw;
   public double elevation;
   public double distance;
   public final RocketFlight.Solution flight = new RocketFlight.Solution();
   private final GunLaying.Lay lay = new GunLaying.Lay();
   private final RocketTruck truck;
   private final HumveeWeaponSystem.Spec spec;

   public GradLaying() {
      this(RocketTruck.GRAD);
   }

   public GradLaying(RocketTruck truck) {
      this.truck = truck;
      this.spec = HumveeWeaponSystem.forVariant(truck == RocketTruck.GRAD ? HumveeVariant.BM21 : HumveeVariant.HIMARS).spec(truck.weapon);
   }

   public GradLaying solve(Vec3 mount, Quat hull, Vec3 target) {
      double azimuth = Math.atan2(target.x() - mount.x(), target.z() - mount.z());
      double least = 0.0;
      this.angles(hull, azimuth, 20.0);

      for (int pass = 0; pass < 6; pass++) {
         Vec3 at = mount.add(
            hull.rotate(
               HumveeWeaponSystem.sightPoint(
                  Vec3.ZERO, this.spec, this.truck.middle, (float)this.lay.yaw, (float)Math.max(0.0, Math.min(55.0, this.lay.elevation))
               )
            )
         );
         double dx = target.x() - at.x();
         double dz = target.z() - at.z();
         this.distance = Math.hypot(dx, dz);
         if (this.distance > 1.0) {
            azimuth = Math.atan2(dx, dz);
         }

         RocketFlight.GRAD.solve(this.distance, target.y() - at.y(), least, this.flight);
         this.angles(hull, azimuth, this.flight.elevation);
         double low = this.truck.leastElevation(this.lay.yaw);
         boolean raised = this.lay.elevation < low - 0.001;
         if (raised) {
            least = Math.max(least, this.flight.elevation) + low - this.lay.elevation + 0.01;
         }

         if (pass >= 2 && !raised) {
            break;
         }
      }

      this.yaw = this.lay.yaw;
      this.elevation = this.lay.elevation;
      return this;
   }

   private void angles(Quat hull, double azimuth, double elevationDegrees) {
      double e = Math.toRadians(elevationDegrees);
      double c = Math.cos(e);
      GunLaying.localAngles(hull, Math.sin(azimuth) * c, Math.sin(e), Math.cos(azimuth) * c, this.lay);
   }

   public int ring() {
      return this.flight.reachable ? this.flight.ring : 0;
   }
}
