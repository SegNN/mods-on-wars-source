package ivf.humvee.light;

import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class MtsLampLayouts {
   private static final Vec3 FORWARD = Vec3.Z;
   private static final Vec3 BACK = new Vec3(0.0, 0.0, -1.0);
   private static final Vec3 TAILGATE = new Vec3(0.0, Math.sin(Math.toRadians(15.0)), -Math.cos(Math.toRadians(15.0)));

   private MtsLampLayouts() {
   }

   static Map<String, List<Lamp>> layouts() {
      HashMap<String, List<Lamp>> map = new HashMap<>(
         Map.of(
            "scout",
            both(
               Lamp.quad(Lamp.Kind.HEAD, 1, 0.7969, 0.5847, 3.4625, 0.18, 0.18, FORWARD),
               Lamp.quad(Lamp.Kind.MARKER, 1, 0.8438, 0.2941, 3.475, 0.2, 0.09, FORWARD),
               Lamp.quad(Lamp.Kind.TAIL, 1, 0.975, 0.6191, -1.3063, 0.12, 0.17, BACK),
               Lamp.quad(Lamp.Kind.REVERSE, 1, 0.975, 0.4722, -1.3063, 0.12, 0.11, BACK),
               Lamp.quad(Lamp.Kind.MARKER, 1, 0.975, 0.3504, -1.3063, 0.12, 0.11, BACK)
            ),
            "merc230",
            both(
               Lamp.quad(Lamp.Kind.HEAD, 1, 0.6563, 0.3091, 4.1513, 0.41, 0.25, FORWARD),
               Lamp.quad(Lamp.Kind.TAIL, 1, 0.725, 0.3216, -1.4125, 0.33, 0.2, BACK),
               Lamp.quad(Lamp.Kind.REVERSE, 1, 0.4313, 0.3216, -1.4125, 0.18, 0.2, BACK)
            ),
            "fordmustang69",
            both(
               Lamp.quad(Lamp.Kind.HEAD, 1, 0.9938, 0.4608, 4.4125, 0.15, 0.15, FORWARD),
               Lamp.quad(Lamp.Kind.HEAD, 1, 0.7125, 0.4608, 4.3313, 0.15, 0.15, FORWARD),
               Lamp.quad(Lamp.Kind.MARKER, 1, 0.9, 0.2108, 4.4062, 0.25, 0.08, FORWARD),
               Lamp.quad(Lamp.Kind.TAIL, 1, 0.875, 0.6166, -1.4671, 0.44, 0.24, TAILGATE),
               Lamp.quad(Lamp.Kind.REVERSE, 1, 0.9437, 0.1858, -1.5, 0.16, 0.08, BACK)
            ),
            "quad",
            both(Lamp.quad(Lamp.Kind.HEAD, 1, 0.275, 0.6287, 1.6781, 0.1, 0.09, FORWARD), Lamp.quad(Lamp.Kind.TAIL, 1, 0.3094, 0.5318, -0.45, 0.15, 0.08, BACK)),
            "uaz469",
            both(
               Lamp.quad(Lamp.Kind.HEAD, 1, 0.612, 0.784, 2.104, 0.254, 0.28, FORWARD),
               Lamp.quad(Lamp.Kind.MARKER, 1, 0.688, 0.532, 2.104, 0.102, 0.112, FORWARD),
               Lamp.quad(Lamp.Kind.TAIL, 1, 0.854, 0.841, -2.333, 0.102, 0.224, BACK)
            ),
            "uaz452",
            both(
               Lamp.quad(Lamp.Kind.HEAD, 1, 0.6813, 0.7642, 2.5594, 0.22, 0.22, FORWARD),
               Lamp.quad(Lamp.Kind.MARKER, 1, 0.7656, 0.5048, 2.5531, 0.13, 0.12, FORWARD),
               Lamp.quad(Lamp.Kind.TAIL, 1, 0.9625, 0.5923, -2.6219, 0.1125, 0.1437, BACK)
            ),
            "vaz2107",
            both(
               Lamp.quad(Lamp.Kind.HEAD, 1, 0.6375, 0.4404, 2.5281, 0.3, 0.23, FORWARD),
               Lamp.quad(Lamp.Kind.MARKER, 1, 0.8375, 0.4404, 2.5281, 0.08, 0.23, FORWARD),
               Lamp.quad(Lamp.Kind.TAIL, 1, 0.6812, 0.4904, -2.5313, 0.18, 0.22, BACK),
               Lamp.quad(Lamp.Kind.REVERSE, 1, 0.45, 0.4248, -2.5313, 0.27, 0.09, BACK),
               Lamp.quad(Lamp.Kind.MARKER, 1, 0.85, 0.4904, -2.5313, 0.14, 0.22, BACK)
            )
         )
      );
      map.putAll(
         Map.of(
            "paz3205",
            both(
               Lamp.quad(Lamp.Kind.HEAD, 1, 0.9125, 0.4555, 3.5733, 0.2, 0.2, FORWARD),
               Lamp.quad(Lamp.Kind.MARKER, 1, 1.2, 0.368, 3.5124, 0.11, 0.11, FORWARD),
               Lamp.quad(Lamp.Kind.TAIL, 1, 0.9813, 0.6805, -4.5313, 0.14, 0.14, BACK),
               Lamp.quad(Lamp.Kind.REVERSE, 1, 0.8031, 0.6805, -4.5313, 0.15, 0.14, BACK),
               Lamp.quad(Lamp.Kind.TAIL, 1, 0.9375, 0.3336, -4.5625, 0.18, 0.14, BACK)
            ),
            "gazelle",
            both(
               Lamp.object(Lamp.Kind.HEAD, 1, "#lamp_head_l", 0.7845, 0.6127, 2.6171, 0.39, 0.3, FORWARD),
               Lamp.quad(Lamp.Kind.MARKER, 1, 0.8938, 0.7394, 2.4796, 0.075, 0.056, new Vec3(0.521, 0.331, 0.787).normalized()),
               Lamp.quad(Lamp.Kind.TAIL, 1, 1.0766, 0.9363, -3.5156, 0.13, 0.18, BACK),
               Lamp.quad(Lamp.Kind.REVERSE, 1, 1.0766, 0.7676, -3.5156, 0.13, 0.14, BACK),
               Lamp.quad(Lamp.Kind.TAIL, 1, 1.0766, 0.627, -3.5156, 0.13, 0.12, BACK)
            ),
            "landcruiser",
            both(
               Lamp.quad(Lamp.Kind.HEAD, 1, 0.654, 0.606, 2.6093, 0.48, 0.144, FORWARD),
               Lamp.quad(Lamp.Kind.MARKER, 1, 0.624, 0.4464, 2.65, 0.228, 0.048, FORWARD),
               Lamp.quad(Lamp.Kind.TAIL, 1, 0.864, 0.5304, -2.9162, 0.15, 0.174, BACK),
               Lamp.quad(Lamp.Kind.REVERSE, 1, 0.864, 0.6504, -2.9162, 0.15, 0.054, BACK)
            ),
            "suburban",
            both(
               Lamp.quad(Lamp.Kind.HEAD, 1, 0.85, 0.5688, 3.0085, 0.462, 0.222, new Vec3(0.36, -0.136, 0.923).normalized()),
               Lamp.quad(Lamp.Kind.MARKER, 1, 1.0844, 0.5594, 2.8719, 0.07, 0.22, new Vec3(1.0, 0.0, 0.0)),
               Lamp.quad(Lamp.Kind.TAIL, 1, 0.9656, 0.6375, -3.55, 0.15, 0.15, BACK),
               Lamp.quad(Lamp.Kind.TAIL, 1, 0.9344, 0.7919, -3.5316, 0.085, 0.11, new Vec3(0.0, 0.277, -0.961).normalized()),
               Lamp.quad(Lamp.Kind.MARKER, 1, 0.9656, 0.475, -3.55, 0.15, 0.12, BACK)
            )
         )
      );
      return map;
   }

   private static List<Lamp> both(Lamp... left) {
      ArrayList<Lamp> out = new ArrayList<>();

      for (Lamp lamp : left) {
         out.add(lamp);
         out.add(lamp.mirrored(lamp.object() == null ? null : lamp.object().replaceFirst("_l$", "_r")));
      }

      return List.copyOf(out);
   }
}
