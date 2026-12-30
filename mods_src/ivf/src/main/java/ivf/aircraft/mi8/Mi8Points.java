package ivf.aircraft.mi8;

import ivf.physics.math.Vec3;
import java.util.List;

public final class Mi8Points {
   public static final double SCALE = 1.2165335838421794;
   public static final double AIRSPEED_SCALE = 1.0;
   public static final Vec3 SEAT_LEFT = new Vec3(0.67, 1.75, 3.82);
   public static final Vec3 SEAT_RIGHT = new Vec3(-0.68, 1.75, 3.82);
   public static final Vec3 SEAT_ENGINEER = new Vec3(0.0, 1.62, 2.95);
   public static final double RECLINE = 8.0;
   public static final List<Vec3> TROOP_SEATS = List.of(
      new Vec3(1.18, 1.48, 0.95),
      new Vec3(1.18, 1.48, 0.0),
      new Vec3(1.18, 1.48, -0.95),
      new Vec3(1.18, 1.48, -1.9),
      new Vec3(-1.18, 1.48, 1.9),
      new Vec3(-1.18, 1.48, 0.95),
      new Vec3(-1.18, 1.48, 0.0),
      new Vec3(-1.18, 1.48, -0.95)
   );
   public static final Vec3 STICK_LEFT_PIVOT = new Vec3(0.715, 1.45, 4.55);
   public static final Vec3 STICK_RIGHT_PIVOT = new Vec3(-0.715, 1.45, 4.55);
   public static final Vec3 STICK_LEFT_GRIP = new Vec3(0.72, 2.2, 4.54);
   public static final Vec3 STICK_RIGHT_GRIP = new Vec3(-0.72, 2.2, 4.54);
   public static final Vec3 COLLECTIVE_LEFT = SEAT_LEFT.add(new Vec3(0.34, 0.1, 0.28));
   public static final Vec3 COLLECTIVE_RIGHT = SEAT_RIGHT.add(new Vec3(0.34, 0.1, 0.28));
   public static final Vec3 ENGINE_LEFT = new Vec3(0.55, 4.05, 1.3);
   public static final Vec3 ENGINE_RIGHT = new Vec3(-0.55, 4.05, 1.3);
   public static final Vec3 EXHAUST_LEFT = new Vec3(1.05, 4.0, -0.1);
   public static final Vec3 EXHAUST_RIGHT = new Vec3(-1.05, 4.0, -0.1);
   public static final Vec3 GEARBOX = new Vec3(0.0, 4.45, -1.1);
   public static final Vec3 ROTOR_HUB = Mi8Geometry.ROTOR_HUB;
   public static final Vec3 TAIL_ROTOR_HUB = new Vec3(0.82, Mi8Geometry.TAIL_ROTOR_HUB.y(), Mi8Geometry.TAIL_ROTOR_HUB.z());
   public static final double WHEEL_BOTTOM = -0.1;
   public static final Vec3 WHEEL_LEFT = Mi8Geometry.WHEEL_LEFT;
   public static final Vec3 WHEEL_RIGHT = Mi8Geometry.WHEEL_RIGHT;
   public static final Vec3 WHEEL_NOSE = Mi8Geometry.WHEEL_NOSE;
   public static final List<Vec3> PYLONS = List.of(
      new Vec3(4.056, 1.369, -0.805),
      new Vec3(3.374, 1.369, -0.805),
      new Vec3(2.654, 1.369, -0.805),
      new Vec3(-2.654, 1.369, -0.805),
      new Vec3(-3.374, 1.369, -0.805),
      new Vec3(-4.056, 1.369, -0.805)
   );
   public static final Vec3 HOLDER_HALF = new Vec3(0.085, 0.28, 0.945);
   public static final double HOLDER_ABOVE = 0.28;
   public static final Vec3 DOOR = new Vec3(1.5, 1.2, 2.17);
   public static final Vec3 CLAMSHELL = new Vec3(0.0, 1.0, -6.5);

   private Mi8Points() {
   }
}
