package ivf.humvee;

import ivf.physics.math.Vec3;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class VehicleTrunks {
   public static final int SLOTS = 27;
   public static final double BEHIND = 3.0;
   public static final double INSIDE = 0.6;
   public static final double SIDE = 0.55;
   public static final double HEIGHT = 1.9;
   private static final Map<String, List<String>> DOORS = Map.of(
      "humvee",
      List.of("bagaz", "bagaz_2"),
      "tigr",
      List.of("hatch3", "hatch4"),
      "scorpion",
      List.of("door_back"),
      "maxxpro",
      List.of("bagaz_2"),
      "uaz469",
      List.of("tailgate"),
      "uaz452",
      List.of("door_rear_left", "door_rear_right"),
      "vaz2107",
      List.of("trunk"),
      "gazelle",
      List.of("door_rear_left", "door_rear_right"),
      "landcruiser",
      List.of("tailgate"),
      "suburban",
      List.of("tailgate", "liftglass")
   );
   private static final Map<HumveeVariant, VehicleTrunks.Opening> OPENINGS = openings();

   private VehicleTrunks() {
   }

   private static Map<HumveeVariant, VehicleTrunks.Opening> openings() {
      EnumMap<HumveeVariant, VehicleTrunks.Opening> out = new EnumMap<>(HumveeVariant.class);

      for (HumveeVariant variant : HumveeVariant.values()) {
         List<String> doors = DOORS.get(variant.family());
         if (doors != null) {
            List<HumveeSpec.Panel> panels = variant.panels().stream().filter(px -> doors.contains(px.mesh())).toList();
            if (!panels.isEmpty()) {
               double y = 0.0;
               double z = Double.POSITIVE_INFINITY;
               double span = 0.0;

               for (HumveeSpec.Panel p : panels) {
                  y += p.pivot().y();
                  z = Math.min(z, p.pivot().z());
                  span = Math.max(span, Math.abs(p.pivot().x()));
               }

               out.put(
                  variant,
                  new VehicleTrunks.Opening(panels.stream().map(HumveeSpec.Panel::mesh).toList(), new Vec3(0.0, y / panels.size(), z), Math.max(0.7, span))
               );
            }
         }
      }

      return out;
   }

   public static VehicleTrunks.Opening opening(HumveeVariant variant) {
      return variant == null ? null : OPENINGS.get(variant);
   }

   public static boolean has(HumveeVariant variant) {
      return opening(variant) != null;
   }

   public static boolean reaches(HumveeVariant variant, Vec3 local, double slack) {
      VehicleTrunks.Opening o = opening(variant);
      if (o != null && local != null) {
         double behind = o.centre().z() - local.z();
         return behind >= -0.6 - slack
            && behind <= 3.0 + slack
            && Math.abs(local.x() - o.centre().x()) <= o.halfSpan() + 0.55 + slack
            && Math.abs(local.y() - o.centre().y()) <= 1.9 + slack;
      } else {
         return false;
      }
   }

   public record Opening(List<String> doors, Vec3 centre, double halfSpan) {
   }
}
