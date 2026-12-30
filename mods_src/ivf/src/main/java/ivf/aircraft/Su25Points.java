package ivf.aircraft;

import ivf.physics.math.Vec3;
import java.util.List;

public final class Su25Points {
   public static final double AIRSPEED_SCALE = 4.0;
   public static final Vec3 SEAT = new Vec3(0.0, 1.03729, 3.69536);
   public static final Vec3 CANNON = new Vec3(0.37998, 0.09418, 6.78921);
   public static final Vec3 ENGINE_LEFT = new Vec3(0.86956, 0.84699, -4.63142);
   public static final Vec3 ENGINE_RIGHT = new Vec3(-0.91644, 0.84699, -4.63142);
   public static final Vec3 MAIN_WHEEL_LEFT = new Vec3(1.81814, -0.72264, -0.62047);
   public static final Vec3 MAIN_WHEEL_RIGHT = new Vec3(-1.82234, -0.72264, -0.62047);
   public static final Vec3 NOSE_WHEEL = new Vec3(0.0, -1.04682, 3.39348);
   public static final List<Vec3> PYLONS = List.of(
      new Vec3(6.40162, 1.07234, -1.59585),
      new Vec3(5.472, 0.86734, -0.77118),
      new Vec3(4.55493, 0.94582, -0.48989),
      new Vec3(3.50762, 0.94582, -0.12163),
      new Vec3(2.54684, 0.94582, 0.00941),
      new Vec3(-2.54684, 0.94582, 0.00941),
      new Vec3(-3.50762, 0.94582, -0.12163),
      new Vec3(-4.55493, 0.94582, -0.48989),
      new Vec3(-5.472, 0.86734, -0.77118),
      new Vec3(-6.40162, 1.07234, -1.59585)
   );

   private Su25Points() {
   }
}
