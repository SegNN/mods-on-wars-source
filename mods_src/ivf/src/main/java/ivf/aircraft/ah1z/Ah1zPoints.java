package ivf.aircraft.ah1z;

import ivf.physics.math.Vec3;
import java.util.List;

public final class Ah1zPoints {
   public static final double SCALE = 1.2836035543403963;
   public static final double AIRSPEED_SCALE = 1.0;
   public static final Vec3 SEAT_FRONT = new Vec3(-0.0087, 2.13859, 3.73195);
   public static final Vec3 SEAT_REAR = new Vec3(-0.0087, 2.24185, 2.17775);
   public static final double RECLINE_FRONT = 5.0;
   public static final double RECLINE_REAR = 15.0;
   public static final Vec3 STICK_FRONT_PIVOT = new Vec3(-0.39251, 2.12468, 4.1755);
   public static final Vec3 STICK_REAR_PIVOT = new Vec3(-0.39251, 2.46726, 2.58333);
   public static final Vec3 STICK_FRONT_GRIP = new Vec3(-0.405, 2.35, 4.19);
   public static final Vec3 STICK_REAR_GRIP = new Vec3(-0.385, 2.66, 2.62);
   public static final Vec3 COLLECTIVE_FRONT = SEAT_FRONT.add(new Vec3(0.36, 0.12, 0.32));
   public static final Vec3 COLLECTIVE_REAR = SEAT_REAR.add(new Vec3(0.36, 0.12, 0.32));
   public static final List<Vec3> PYLONS = List.of(
      new Vec3(2.98499, 2.29213, 0.12624),
      new Vec3(2.64567, 1.54336, 0.0532),
      new Vec3(1.89504, 1.48928, 0.23971),
      new Vec3(-1.89504, 1.48928, 0.23971),
      new Vec3(-2.67567, 1.54336, 0.0532),
      new Vec3(-2.98499, 2.29213, 0.12624)
   );
   public static final double PYLON_PITCH_DEGREES = -5.0;
   public static final Vec3 TURRET = new Vec3(0.0, 1.08135, 4.28237);
   public static final Vec3 TURRET_PITCH_PIVOT = TURRET.add(new Vec3(0.0077, -0.04025, 0.23659));
   public static final Vec3 TURRET_MUZZLE = TURRET.add(new Vec3(0.0077, 0.06348, 2.17031));
   public static final double TURRET_AZIMUTH = 110.0;
   public static final double TURRET_ELEVATION_UP = 20.9;
   public static final double TURRET_ELEVATION_DOWN = -50.0;
   public static final Vec3 ENGINE_SLOT = new Vec3(0.0, 2.609375, -1.353125);
   public static final Vec3 ENGINE_LEFT = new Vec3(0.63, 2.98, -1.64);
   public static final Vec3 ENGINE_RIGHT = new Vec3(-0.63, 2.98, -1.64);
   public static final Vec3 EXHAUST_LEFT = new Vec3(1.36, 2.98, -4.35);
   public static final Vec3 EXHAUST_RIGHT = new Vec3(-1.36, 2.98, -4.35);
   public static final Vec3 SKID_LEFT = new Vec3(1.40568, 0.49146, -1.154);
   public static final Vec3 SKID_RIGHT = new Vec3(-1.40568, 0.49146, -1.154);
   public static final double SKID_BOTTOM = 0.262;
   public static final Vec3 ROTOR_HUB = Ah1zGeometry.ROTOR_HUB;
   public static final Vec3 TAIL_ROTOR_HUB = new Vec3(0.6625, Ah1zGeometry.TAIL_ROTOR_HUB.y(), Ah1zGeometry.TAIL_ROTOR_HUB.z());

   private Ah1zPoints() {
   }

   public static boolean tipStation(int station) {
      return station == 0 || station == PYLONS.size() - 1;
   }
}
