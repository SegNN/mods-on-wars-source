package ivf.aircraft.ah1z;

import ivf.aircraft.stores.Loadout;
import ivf.aircraft.weapons.Blast;
import ivf.aircraft.weapons.IrSeeker;
import ivf.aircraft.weapons.Rocket;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public final class Ah1zArmament {
   public static final int GUN_CAPACITY = 750;
   public static final int INPUT_TIMEOUT = 5;
   public static final int MISSILE_DELAY = 12;
   public static final double GUN_RATE = 0.6083333333333333;
   public static final double GUN_SPEED = 1030.0;
   public static final double MIN_MISSILE_RANGE = 50.0;
   public static final int GUN_SPOOL_TICKS = 6;
   public static final Rocket HELLFIRE = new Rocket(25.0, 125.0, 3.2, 7.0E-5, 1.1, 35.0, 0.0, 0.25, 0.0, 18.0);
   public static final Rocket SIDEWINDER = new Rocket(40.0, 240.0, 3.0, 1.1E-4, 2.2, 18.0, 5.0, 0.35, 0.0, 35.0);
   public static final IrSeeker AIM9_SEEKER = new IrSeeker(8.16326530612245E-8, Math.toRadians(2.0), Math.toRadians(40.0), 35.0, 0.3);
   public static final Blast HELLFIRE_BLAST = new Blast(
      45.0, 9.0, 600.0, 3.5, 130000.0, 240.0, 9.0, 0.45, new ArmorBallistics.Projectile(0.5, 178.0, 5000.0, 850.0, ArmorBallistics.Kind.HEAT)
   );
   public static final Blast AIM9_BLAST = new Blast(30.0, 8.0, 140.0, 3.0, 40000.0, 80.0, 6.0, 0.4);

   private Ah1zArmament() {
   }

   public static double gunRate(double spool) {
      return 0.6083333333333333 * Math.max(0.0, Math.min(1.0, spool));
   }

   public static Vec3 gunMuzzle(double azimuth, double elevation) {
      Quat yaw = Quat.axisAngle(Vec3.Y, Math.toRadians(azimuth));
      Quat pitch = Quat.axisAngle(Vec3.X, -Math.toRadians(elevation));
      Vec3 hinge = Ah1zPoints.TURRET_PITCH_PIVOT.subtract(Ah1zPoints.TURRET);
      return Ah1zPoints.TURRET.add(yaw.rotate(hinge.add(pitch.rotate(Ah1zPoints.TURRET_MUZZLE.subtract(Ah1zPoints.TURRET_PITCH_PIVOT)))));
   }

   public static Vec3 rail(Loadout.Slot slot) {
      int n = slot.type().rounds() - slot.rounds();
      if (slot.type() == Ah1zStores.AIM9) {
         return new Vec3(-0.14, 0.0, 1.6);
      } else {
         return n < 2
            ? new Vec3(n == 0 ? 0.2359635 : -0.2364395, n == 0 ? -0.135788 : -0.1402835, 1.2)
            : new Vec3(n == 2 ? 0.17958 : -0.18079, -0.5331565, 1.2);
      }
   }

   public static int count(Ah1zLoadout loadout, Ah1zTss.Weapon weapon) {
      int count = 0;

      for (Loadout.Slot s : loadout.slots()) {
         if (!s.empty() && matches(s, weapon)) {
            count += s.rounds();
         }
      }

      return count;
   }

   public static boolean matches(Loadout.Slot s, Ah1zTss.Weapon weapon) {
      return !s.empty()
         && (
            weapon == Ah1zTss.Weapon.SIDEWINDER
               ? s.type() == Ah1zStores.AIM9
               : weapon == Ah1zTss.Weapon.HELLFIRE && (s.type() == Ah1zStores.HELLFIRE_X2 || s.type() == Ah1zStores.HELLFIRE_X4)
         );
   }
}
