package ivf.forge.client.sight;

import ivf.physics.math.Vec3;
import java.util.Map;

public final class IronSights {
   public static final String MODEL = "ivf:objmodels/qmp/weapons/iron_sights.obj";
   public static final String TEXTURE = "ivf:textures/qmp/weapons/iron_sights.png";
   private static final double BACK = 0.21;
   private static final Map<String, Vec3> EYES = Map.of(
      "humvee_m2",
      eye(-0.002, 0.725, 0.745),
      "m2_mrap",
      eye(-0.002, 0.725, 0.745),
      "varta_m2",
      eye(-0.002, 0.725, 0.745),
      "humvee_mk19",
      eye(0.002, 0.845, 0.6),
      "mk19_mrap",
      eye(0.002, 0.845, 0.6),
      "varta_mk19",
      eye(0.002, 0.845, 0.6),
      "humvee_dshk",
      eye(0.002, 0.745, 0.735),
      "dshk_mrap",
      eye(0.002, 0.745, 0.735),
      "varta_dshk",
      eye(0.002, 0.745, 0.735)
   );
   private static double shown;
   private static long at;

   private IronSights() {
   }

   private static Vec3 eye(double x, double line, double rear) {
      return new Vec3(x, line, rear - 0.21);
   }

   public static Vec3 eye(String armament) {
      return EYES.get(armament);
   }

   public static double lean(boolean down) {
      long now = System.nanoTime();
      double dt = at == 0L ? 0.0 : Math.min(0.1, (now - at) / 1.0E9);
      at = now;
      shown = Math.max(0.0, Math.min(1.0, shown + (down ? dt : -dt) / 0.22));
      return shown * shown * (3.0 - 2.0 * shown);
   }
}
