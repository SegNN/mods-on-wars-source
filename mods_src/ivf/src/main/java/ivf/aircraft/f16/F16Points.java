package ivf.aircraft.f16;

import ivf.physics.math.Vec3;
import java.util.List;

public final class F16Points {
   public static final double MODEL_SCALE = 1.216931216931217;
   public static final double AIRSPEED_SCALE = 4.0;
   public static final Vec3 SEAT = new Vec3(0.0, 2.3, 6.15);
   public static final Vec3 CANOPY_MIN = new Vec3(-0.633, 2.803, 4.864);
   public static final Vec3 CANOPY_MAX = new Vec3(0.631, 3.772, 7.88);
   public static final Vec3 HUD_MIN = new Vec3(-0.48, 2.76, 7.32);
   public static final Vec3 HUD_MAX = new Vec3(0.48, 3.08, 7.89);
   public static final Vec3 NOZZLE_EXIT = new Vec3(0.0, 2.427, -6.213);
   public static final double NOZZLE_DIAMETER = 1.38;
   public static final Vec3 INTAKE = new Vec3(0.0, 1.62, 5.72);
   public static final Vec3 NOSE_WHEEL = new Vec3(0.0268, 0.3402, 4.681);
   public static final Vec3 MAIN_WHEEL_LEFT = new Vec3(1.0325, 0.4034, 0.2306);
   public static final Vec3 MAIN_WHEEL_RIGHT = new Vec3(-1.0325, 0.4034, 0.2306);
   public static final double NOSE_WHEEL_DRAWN_DIAMETER = 0.5;
   public static final double MAIN_WHEEL_DRAWN_DIAMETER = 0.776;
   public static final Vec3 NOSE_STRUT_TOP = new Vec3(0.0, 1.371, 4.651);
   public static final Vec3 MAIN_STRUT_TOP_LEFT = new Vec3(0.7, 2.0, 0.47);
   public static final Vec3 MAIN_STRUT_TOP_RIGHT = new Vec3(-0.7, 2.0, 0.47);
   public static final List<Vec3> PYLONS = List.of(
      new Vec3(5.6578, 2.2988, -0.5713),
      new Vec3(4.7906, 1.8697, -0.164),
      new Vec3(3.6797, 1.829, 0.5289),
      new Vec3(2.216, 1.8814, 0.4837),
      new Vec3(0.0, 1.27, 0.5),
      new Vec3(-2.216, 1.8814, 0.4837),
      new Vec3(-3.6797, 1.8284, 0.5288),
      new Vec3(-4.7906, 1.8697, -0.164),
      new Vec3(-5.6578, 2.2988, -0.5713)
   );
   public static final Vec3 GUN_MUZZLE = new Vec3(0.78, 2.86, 4.4);
   public static final Vec3 LIGHT_LEFT = new Vec3(0.9, 1.86, 4.95);
   public static final Vec3 LIGHT_RIGHT = new Vec3(-0.9, 1.86, 4.95);
   public static final Vec3 LIGHT_FIN = new Vec3(-0.01, 6.32, -5.78);
   public static final Vec3 LIGHT_SPINE = new Vec3(0.0, 3.5, -3.52);
   public static final Vec3 LIGHT_BELLY = new Vec3(0.0, 1.43, -1.81);

   private F16Points() {
   }
}
