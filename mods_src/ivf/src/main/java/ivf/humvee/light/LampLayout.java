package ivf.humvee.light;

import ivf.humvee.HumveeVariant;
import ivf.humvee.PitBikeSpec;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class LampLayout {
   private static final Vec3 FORWARD = Vec3.Z;
   private static final Vec3 BACK = new Vec3(0.0, 0.0, -1.0);
   private static final Map<String, List<Lamp>> BY_FAMILY = new HashMap<>();
   private static final List<Lamp> URAL_SEARCH = List.of(Lamp.quad(Lamp.Kind.SEARCH, 1, 1.275, 2.1328, 2.665, 0.24, 0.24, FORWARD));
   private static final Map<String, List<Lamp>> SEARCH = Map.of(
      "maxxpro",
      both(Lamp.quad(Lamp.Kind.SEARCH, 1, 0.7125, 2.9627, 1.525, 0.156, 0.156, FORWARD)),
      "varta",
      both(Lamp.quad(Lamp.Kind.SEARCH, 1, 1.15, 2.3675, 1.425, 0.1375, 0.1375, FORWARD)),
      "kamaz4350",
      List.of(Lamp.quad(Lamp.Kind.SEARCH, 1, 1.5625, 3.1063, 3.8625, 0.18, 0.18, FORWARD)),
      "bm21",
      URAL_SEARCH,
      "ural4320",
      URAL_SEARCH,
      "ural4320_s60",
      URAL_SEARCH,
      "brdm2",
      List.of(
         Lamp.quad(Lamp.Kind.SEARCH, -1, -0.8625, 1.7292, 2.1375, 0.2625, 0.2625, FORWARD),
         Lamp.quad(Lamp.Kind.GUN_SEARCH, -1, -0.35, 0.6667, 0.98125, 0.2625, 0.2625, FORWARD)
      ),
      "btr80",
      List.of(Lamp.quad(Lamp.Kind.SEARCH, -1, -0.5375, 1.1449, 1.9125, 0.3125, 0.3125, FORWARD)),
      "btr80up",
      List.of(
         Lamp.quad(Lamp.Kind.SEARCH, -1, -0.5375, 1.1449, 1.9125, 0.3125, 0.3125, FORWARD),
         Lamp.quad(Lamp.Kind.GUN_SEARCH, -1, -0.35, 0.6574, 0.98125, 0.2625, 0.2625, FORWARD)
      ),
      "humvee4",
      List.of(
         Lamp.quad(Lamp.Kind.SEARCH, 1, 0.375, 1.5637, 3.1875, 0.169, 0.169, FORWARD),
         Lamp.quad(Lamp.Kind.SEARCH, -1, -0.375, 1.5637, 3.1875, 0.169, 0.169, FORWARD),
         Lamp.quad(Lamp.Kind.SEARCH, 1, 1.3875, 2.1262, 1.2, 0.181, 0.181, FORWARD)
      )
   );
   private static final Map<HumveeVariant, List<Lamp>> BY_VARIANT = new EnumMap<>(HumveeVariant.class);

   private LampLayout() {
   }

   private static List<Lamp> both(Lamp... left) {
      ArrayList<Lamp> out = new ArrayList<>();

      for (Lamp lamp : left) {
         out.add(lamp);
         out.add(lamp.mirrored(null));
      }

      return List.copyOf(out);
   }

   public static List<Lamp> lamps(HumveeVariant variant) {
      List<Lamp> lamps = BY_VARIANT.get(variant);
      if (lamps == null) {
         throw new IllegalArgumentException("No lamp layout for " + variant);
      } else {
         return lamps;
      }
   }

   public static List<Vec3> beamOrigins(HumveeVariant variant) {
      Vec3 left = null;
      Vec3 right = null;

      for (Lamp lamp : lamps(variant)) {
         if (lamp.kind() == Lamp.Kind.HEAD) {
            if (lamp.side() > 0 && (left == null || lamp.center().z() > left.z())) {
               left = lamp.center();
            }

            if (lamp.side() < 0 && (right == null || lamp.center().z() > right.z())) {
               right = lamp.center();
            }
         }
      }

      if (left != null && right != null) {
         return List.of(left.add(new Vec3(0.0, 0.0, 0.04)), right.add(new Vec3(0.0, 0.0, 0.04)));
      } else {
         throw new IllegalStateException("No headlights on both sides of " + variant);
      }
   }

   public static BeamSpec beam(LightMode mode) {
      return switch (mode) {
         case LOW -> BeamSpec.LOW;
         case HIGH -> BeamSpec.HIGH;
         case OFF -> throw new IllegalArgumentException("No beam when the lights are off");
      };
   }

   static {
      BY_FAMILY.put(
         "humvee",
         both(
            Lamp.quad(Lamp.Kind.HEAD, 1, 0.6125, 1.095, 2.959, 0.225, 0.225, FORWARD),
            Lamp.quad(Lamp.Kind.MARKER, 1, 0.975, 1.1137, 2.856, 0.13, 0.13, FORWARD),
            Lamp.quad(Lamp.Kind.TAIL, 1, 1.075, 1.0762, -2.7, 0.17, 0.17, BACK),
            Lamp.quad(Lamp.Kind.TAIL, 1, 1.0875, 0.8637, -2.6813, 0.118, 0.118, BACK)
         )
      );
      BY_FAMILY.put(
         "maxxpro",
         both(
            Lamp.quad(Lamp.Kind.HEAD, 1, 1.17, 0.7377, 3.932, 0.15, 0.15, new Vec3(0.39, 0.0, 0.92).normalized()),
            Lamp.quad(Lamp.Kind.HEAD, 1, 0.9938, 1.0877, 3.552, 0.21, 0.21, FORWARD),
            Lamp.quad(Lamp.Kind.MARKER, 1, 1.23, 1.084, 3.552, 0.19, 0.23, FORWARD),
            Lamp.quad(Lamp.Kind.TAIL, 1, 1.025, 0.9564, -2.702, 0.15, 0.1375, BACK),
            Lamp.quad(Lamp.Kind.REVERSE, 1, 0.8375, 0.9564, -2.702, 0.15, 0.1375, BACK)
         )
      );
      BY_FAMILY.put(
         "sprutb",
         List.of(
            Lamp.quad(Lamp.Kind.HEAD, 1, 0.35, 0.2499, 3.5125, 0.0875, 0.1, FORWARD),
            Lamp.quad(Lamp.Kind.HEAD, -1, -0.35, 0.2499, 3.5125, 0.0875, 0.1, FORWARD),
            Lamp.quad(Lamp.Kind.TAIL, 1, 0.35, 0.1874, -0.3125, 0.12, 0.09, BACK),
            Lamp.quad(Lamp.Kind.TAIL, -1, -0.35, 0.1874, -0.3125, 0.12, 0.09, BACK)
         )
      );
      Vec3 vartaFront = new Vec3(0.586, 0.0, 0.81).normalized();
      BY_FAMILY.put(
         "varta",
         both(
            Lamp.quad(Lamp.Kind.HEAD, 1, 0.9393, 0.8675, 3.7005, 0.21, 0.21, vartaFront),
            Lamp.quad(Lamp.Kind.MARKER, 1, 1.13, 0.8675, 3.534, 0.13, 0.2, vartaFront),
            Lamp.quad(Lamp.Kind.TAIL, 1, 1.156, 0.4175, -3.208, 0.1625, 0.15, BACK),
            Lamp.quad(Lamp.Kind.REVERSE, 1, 0.9625, 0.4175, -3.208, 0.1625, 0.15, BACK),
            Lamp.quad(Lamp.Kind.TAIL, 1, 0.931, 2.352, -3.152, 0.1125, 0.069, BACK)
         )
      );
      Vec3 tigrFront = new Vec3(0.1125, 0.1933, 0.9747).normalized();
      BY_FAMILY.put(
         "tigr",
         both(
            Lamp.quad(Lamp.Kind.HEAD, 1, 0.996, 1.344, 2.736, 0.284, 0.313, tigrFront),
            Lamp.quad(Lamp.Kind.MARKER, 1, 1.274, 1.4375, 2.685, 0.114, 0.125, tigrFront),
            Lamp.quad(Lamp.Kind.MARKER, 1, 1.281, 0.988, -3.048, 0.187, 0.1, BACK),
            Lamp.quad(Lamp.Kind.REVERSE, 1, 1.125, 0.988, -3.048, 0.125, 0.1, BACK),
            Lamp.quad(Lamp.Kind.TAIL, 1, 0.969, 0.988, -3.048, 0.187, 0.1, BACK)
         )
      );
      BY_FAMILY.put(
         "m939",
         both(
            Lamp.quad(Lamp.Kind.HEAD, 1, 0.825, 1.864, 4.37, 0.26, 0.26, FORWARD),
            Lamp.quad(Lamp.Kind.MARKER, 1, 1.237, 1.761, 4.08, 0.16, 0.16, FORWARD),
            Lamp.quad(Lamp.Kind.TAIL, 1, 0.968, 1.586, -4.664, 0.16, 0.16, BACK),
            Lamp.quad(Lamp.Kind.TAIL, 1, 1.222, 1.586, -4.664, 0.16, 0.16, BACK)
         )
      );
      Vec3 toyotaFront = new Vec3(0.118, 0.0, 1.0).normalized();
      BY_FAMILY.put(
         "toyota",
         both(
            Lamp.quad(Lamp.Kind.HEAD, 1, 0.7625, 1.225, 2.9519, 0.46, 0.29, toyotaFront),
            Lamp.quad(Lamp.Kind.MARKER, 1, 1.075, 1.225, 2.9432, 0.1, 0.29, toyotaFront),
            Lamp.quad(Lamp.Kind.AUX, 1, 0.175, 1.2437, 3.3688, 0.19, 0.19, FORWARD),
            Lamp.quad(Lamp.Kind.AUX, 1, 0.1562, 2.4831, -0.35, 0.19, 0.19, FORWARD),
            Lamp.quad(Lamp.Kind.AUX, 1, 0.5312, 2.4831, -0.35, 0.19, 0.19, FORWARD),
            Lamp.quad(Lamp.Kind.TAIL, 1, 1.0531, 1.0187, -3.0375, 0.15, 0.23, BACK),
            Lamp.quad(Lamp.Kind.REVERSE, 1, 1.0531, 1.25, -3.0375, 0.15, 0.21, BACK),
            Lamp.quad(Lamp.Kind.MARKER, 1, 1.0531, 1.4687, -3.0375, 0.15, 0.2, BACK)
         )
      );
      BY_FAMILY.put(
         "brdm2",
         both(
            Lamp.quad(Lamp.Kind.HEAD, 1, 1.08125, 1.09425, 3.009, 0.19, 0.19, FORWARD),
            Lamp.quad(Lamp.Kind.MARKER, 1, 1.35, 1.145, 2.344, 0.075, 0.056, FORWARD),
            Lamp.quad(Lamp.Kind.TAIL, 1, 1.2156, 1.198, -3.457, 0.119, 0.1375, BACK)
         )
      );
      BY_FAMILY.put(
         "btr80",
         both(
            Lamp.quad(Lamp.Kind.HEAD, 1, 1.3375, 0.27, 2.7625, 0.24, 0.24, FORWARD),
            Lamp.quad(Lamp.Kind.TAIL, 1, 1.031, 0.3387, -5.9625, 0.16, 0.137, BACK),
            Lamp.quad(Lamp.Kind.MARKER, 1, 1.194, 0.3387, -5.9625, 0.16, 0.137, BACK)
         )
      );
      BY_FAMILY.put(
         "ural4320",
         List.of(
            Lamp.object(Lamp.Kind.HEAD, 1, "fara1", 1.0375, 1.0703, 4.2812, 0.27, FORWARD),
            Lamp.object(Lamp.Kind.HEAD, -1, "fara2", -1.0375, 1.0703, 4.2812, 0.27, FORWARD),
            Lamp.object(Lamp.Kind.MARKER, 1, "fara4", 1.35, 1.214, 4.2375, 0.15, FORWARD),
            Lamp.object(Lamp.Kind.MARKER, -1, "fara3", -1.35, 1.214, 4.2375, 0.15, FORWARD),
            Lamp.quad(Lamp.Kind.MARKER, 1, 0.363, 2.748, 2.12, 0.05, 0.05, new Vec3(0.5, 0.0, 0.866).normalized()),
            Lamp.quad(Lamp.Kind.MARKER, -1, -0.363, 2.748, 2.12, 0.05, 0.05, new Vec3(-0.5, 0.0, 0.866).normalized()),
            Lamp.quad(Lamp.Kind.TAIL, 1, 1.0688, 0.6953, -4.735, 0.1875, 0.15, BACK),
            Lamp.quad(Lamp.Kind.TAIL, -1, -1.0688, 0.6953, -4.735, 0.1875, 0.15, BACK),
            Lamp.quad(Lamp.Kind.MARKER, 1, 1.2375, 0.6953, -4.735, 0.125, 0.15, BACK),
            Lamp.quad(Lamp.Kind.MARKER, -1, -1.2375, 0.6953, -4.735, 0.125, 0.15, BACK),
            Lamp.quad(Lamp.Kind.REVERSE, 1, 0.925, 0.6953, -4.735, 0.075, 0.15, BACK),
            Lamp.quad(Lamp.Kind.REVERSE, -1, -0.925, 0.6953, -4.735, 0.075, 0.15, BACK)
         )
      );
      BY_FAMILY.put(
         "kamaz4350",
         both(
            Lamp.quad(Lamp.Kind.HEAD, 1, 1.15, 1.1875, 4.207, 0.28, 0.28, FORWARD),
            Lamp.quad(Lamp.Kind.AUX, 1, 1.45, 0.375, 4.288, 0.21, 0.09, FORWARD),
            Lamp.quad(Lamp.Kind.MARKER, 1, 1.15, 0.619, 4.3635, 0.17, 0.17, FORWARD),
            Lamp.quad(Lamp.Kind.MARKER, 1, 1.331, 0.7875, -5.601, 0.18, 0.14, BACK),
            Lamp.quad(Lamp.Kind.TAIL, 1, 1.119, 0.7875, -5.601, 0.18, 0.14, BACK),
            Lamp.quad(Lamp.Kind.REVERSE, 1, 0.9375, 0.7875, -5.601, 0.12, 0.14, BACK)
         )
      );
      ArrayList<Lamp> himars = new ArrayList<>(
         List.of(
            Lamp.object(Lamp.Kind.HEAD, 1, "fara1", 0.9438, 0.789, 4.375, 0.25, FORWARD),
            Lamp.object(Lamp.Kind.HEAD, -1, "fara2", -0.9438, 0.789, 4.375, 0.25, FORWARD),
            Lamp.object(Lamp.Kind.MARKER, 1, "fara4", 1.2375, 0.8015, 4.294, 0.18, FORWARD),
            Lamp.object(Lamp.Kind.MARKER, -1, "fara3", -1.2375, 0.8015, 4.294, 0.18, FORWARD),
            Lamp.quad(Lamp.Kind.MARKER, 0, 0.0, 3.1015, 3.738, 0.17, 0.0875, FORWARD)
         )
      );
      himars.addAll(
         both(
            Lamp.quad(Lamp.Kind.MARKER, 1, 0.2125, 3.1015, 3.738, 0.17, 0.0875, FORWARD),
            Lamp.quad(Lamp.Kind.MARKER, 1, 0.775, 3.1015, 3.738, 0.17, 0.0875, FORWARD),
            Lamp.quad(Lamp.Kind.MARKER, 1, 1.544, 0.845, 3.969, 0.1375, 0.075, new Vec3(1.0, 0.0, 0.0)),
            Lamp.quad(Lamp.Kind.TAIL, 1, 1.156, 0.6765, -4.327, 0.1875, 0.2125, BACK),
            Lamp.quad(Lamp.Kind.MARKER, 1, 1.35, 0.6765, -4.327, 0.15, 0.2125, BACK),
            Lamp.quad(Lamp.Kind.REVERSE, 1, 0.981, 0.6765, -4.327, 0.1125, 0.2125, BACK)
         )
      );
      BY_FAMILY.put("himars", List.copyOf(himars));
      BY_FAMILY.put(
         "scorpion",
         both(
            Lamp.quad(Lamp.Kind.HEAD, 1, 0.869, 0.775, 3.085, 0.3, 0.3, FORWARD),
            Lamp.quad(Lamp.Kind.MARKER, 1, 1.106, 0.894, 3.19, 0.12, 0.12, FORWARD),
            Lamp.quad(Lamp.Kind.MARKER, 1, 1.209, 0.641, -2.845, 0.144, 0.144, BACK),
            Lamp.quad(Lamp.Kind.TAIL, 1, 1.066, 0.641, -2.845, 0.144, 0.144, BACK),
            Lamp.quad(Lamp.Kind.REVERSE, 1, 1.2125, 0.325, -3.07, 0.1, 0.125, BACK)
         )
      );
      BY_FAMILY.put("ural4320_s60", BY_FAMILY.get("ural4320"));
      BY_FAMILY.put("bm21", BY_FAMILY.get("ural4320"));
      Vec3 plate = PitBikeSpec.PLATE;
      Vec3 tail = PitBikeSpec.TAIL;
      BY_FAMILY.put(
         "pitbike",
         both(
            Lamp.quad(Lamp.Kind.HEAD, 1, 0.044, plate.y(), plate.z(), 0.086, 0.115, PitBikeSpec.PLATE_NORMAL),
            Lamp.quad(Lamp.Kind.TAIL, 1, 0.02, tail.y(), tail.z(), 0.037, 0.034, PitBikeSpec.TAIL_NORMAL)
         )
      );
      BY_FAMILY.putAll(MtsLampLayouts.layouts());

      for (HumveeVariant v : HumveeVariant.values()) {
         List<Lamp> lamps = BY_FAMILY.get(v.family());
         if (lamps != null) {
            List<Lamp> search = SEARCH.get(
               v.family().equals("humvee") ? (v.armored() ? "humvee4" : "humvee") : (v == HumveeVariant.BTR80UP ? "btr80up" : v.family())
            );
            if (search != null) {
               lamps = new ArrayList<>(lamps);
               lamps.addAll(search);
            }

            BY_VARIANT.put(v, List.copyOf(lamps));
         }
      }
   }
}
