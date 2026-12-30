package ivf.aircraft.f16;

import ivf.aircraft.ah1z.Ah1zArmament;
import ivf.aircraft.stores.StoreBallistics;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.stores.Su25Armament;
import ivf.aircraft.weapons.Blast;
import ivf.aircraft.weapons.IrSeeker;
import ivf.aircraft.weapons.Rocket;
import ivf.physics.math.Vec3;

public final class F16Armament {
   public static final int GUN_ROUNDS = 511;
   public static final double GUN_RATE = 2.5;
   public static final double GUN_SPEED = 1030.0;
   public static final double GUN_SPREAD = 0.0028;
   public static final double GUN_RECOIL = 120.0;
   public static final Vec3 GUN_AXIS = Vec3.Z;
   public static final double GUN_TIME = 3.0;
   public static final double GUN_DEFAULT = 0.9;
   public static final Rocket AIM9_FLIGHT = Ah1zArmament.SIDEWINDER;
   public static final IrSeeker AIM9_SEEKER = Ah1zArmament.AIM9_SEEKER;
   public static final Blast AIM9_BLAST = Ah1zArmament.AIM9_BLAST;
   public static final Rocket AIM120_FLIGHT = new Rocket(40.0, 170.0, 6.0, 6.0E-5, 1.7, 45.0, 8.0, 0.4, 0.0, 40.0);
   public static final Blast AIM120_BLAST = Su25Armament.R73;
   public static final Blast BOMB_BLAST = Su25Armament.FAB_250;
   public static final double BOMB_ARMING = 2.0;
   public static final Rocket BOMB = StoreBallistics.spec(F16Stores.MK82, 2.0, 0.0);
   public static final Rocket GUIDED_BOMB = StoreBallistics.spec(F16Stores.GBU12, 2.0, 0.12);
   public static final double IR_CONE = Math.toRadians(8.0);
   public static final double IR_RANGE = 3500.0;
   public static final double RADAR_CONE = Math.toRadians(30.0);
   public static final double RADAR_RANGE = 8000.0;
   public static final double TRACK_CONE = Math.toRadians(60.0);
   public static final double TRACK_RANGE = 1.3;
   public static final double GROUND_RANGE = 5000.0;
   public static final int FLARES = 60;
   public static final Vec3 FLARE_LEFT = new Vec3(0.55, 1.6, -3.6);
   public static final Vec3 FLARE_RIGHT = new Vec3(-0.55, 1.6, -3.6);

   private F16Armament() {
   }

   public static F16Armament.Use use(StoreType type) {
      if (type == F16Stores.AIM9M) {
         return F16Armament.Use.IR_MISSILE;
      } else if (type == F16Stores.AIM120C) {
         return F16Armament.Use.RADAR_MISSILE;
      } else if (type == F16Stores.GBU12) {
         return F16Armament.Use.GUIDED_BOMB;
      } else {
         return type == F16Stores.MK82 ? F16Armament.Use.BOMB : F16Armament.Use.DROP_TANK;
      }
   }

   public static boolean airToAir(StoreType type) {
      F16Armament.Use u = type == null ? null : use(type);
      return u == F16Armament.Use.IR_MISSILE || u == F16Armament.Use.RADAR_MISSILE;
   }

   public static Rocket flight(StoreType type) {
      return switch (use(type)) {
         case IR_MISSILE -> AIM9_FLIGHT;
         case RADAR_MISSILE -> AIM120_FLIGHT;
         case BOMB -> BOMB;
         case GUIDED_BOMB -> GUIDED_BOMB;
         case DROP_TANK -> null;
      };
   }

   public static Blast blast(StoreType type) {
      return switch (use(type)) {
         case IR_MISSILE -> AIM9_BLAST;
         case RADAR_MISSILE -> AIM120_BLAST;
         case BOMB, GUIDED_BOMB -> BOMB_BLAST;
         case DROP_TANK -> null;
      };
   }

   public static IrSeeker seeker(StoreType type) {
      return type == F16Stores.AIM9M ? AIM9_SEEKER : null;
   }

   public static double lockCone(StoreType type) {
      return type == F16Stores.AIM9M ? IR_CONE : (type == F16Stores.AIM120C ? RADAR_CONE : 0.0);
   }

   public static double lockRange(StoreType type) {
      return type == F16Stores.AIM9M ? 3500.0 : (type == F16Stores.AIM120C ? 8000.0 : 5000.0);
   }

   public static Vec3 round(Vec3 muzzle, Vec3 axis, Vec3 velocity, double time) {
      Vec3 v = velocity.add(axis.multiply(1030.0));
      return muzzle.add(v.multiply(time)).add(new Vec3(0.0, -4.903325 * time * time, 0.0));
   }

   public static double timeOfFlight(Vec3 axis, Vec3 velocity, double range) {
      return range / Math.max(50.0, 1030.0 + velocity.dot(axis));
   }

   public static enum Use {
      IR_MISSILE,
      RADAR_MISSILE,
      BOMB,
      GUIDED_BOMB,
      DROP_TANK;
   }
}
