package ivf.physics.tracks;

import ivf.physics.math.Vec3;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class TrackedStowage {
   private static final Map<String, List<TrackedStowage.Box>> BOXES = Map.of(
      "bmp2",
      List.of(new TrackedStowage.Box(true, new Vec3(0.0, -0.98, 0.0), new Vec3(0.42, 0.18, 0.35))),
      "bmp2d",
      List.of(new TrackedStowage.Box(true, new Vec3(0.0, -0.98, 0.0), new Vec3(0.42, 0.18, 0.35))),
      "t72a",
      List.of(new TrackedStowage.Box(false, new Vec3(0.0, 0.88, -0.31), new Vec3(0.92, 0.16, 0.92))),
      "t72av",
      List.of(new TrackedStowage.Box(false, new Vec3(0.0, 0.88, -0.31), new Vec3(0.92, 0.16, 0.92))),
      "m2a3",
      List.of(
         new TrackedStowage.Box(true, new Vec3(0.28, -0.95, -0.25), new Vec3(0.3, 0.18, 0.3)),
         new TrackedStowage.Box(false, new Vec3(-1.45, 1.4, -2.4), new Vec3(0.22, 0.28, 0.5))
      ),
      "m2a3_brat",
      List.of(
         new TrackedStowage.Box(true, new Vec3(0.28, -0.95, -0.25), new Vec3(0.3, 0.18, 0.3)),
         new TrackedStowage.Box(false, new Vec3(-1.45, 1.4, -2.4), new Vec3(0.22, 0.28, 0.5))
      ),
      "m1a2",
      List.of(new TrackedStowage.Box(true, new Vec3(-0.07, 1.6, -2.32), new Vec3(1.0, 0.3, 0.66)))
   );
   private static final Map<String, List<TrackedStowage.Box>> BOXES_145 = Map.of(
      "t64b",
      List.of(new TrackedStowage.Box(false, new Vec3(0.0, 0.82, 0.0), new Vec3(0.92, 0.16, 0.92))),
      "t64bv",
      List.of(new TrackedStowage.Box(false, new Vec3(0.0, 0.82, 0.0), new Vec3(0.92, 0.16, 0.92))),
      "t64bm2",
      List.of(new TrackedStowage.Box(false, new Vec3(0.0, 0.82, 0.0), new Vec3(0.92, 0.16, 0.92))),
      "t84oplot",
      List.of(new TrackedStowage.Box(false, new Vec3(-0.066, 0.55, 0.0), new Vec3(0.92, 0.16, 0.92))),
      "leopard2a6",
      List.of(
         new TrackedStowage.Box(true, new Vec3(0.6, 0.65, -3.3), new Vec3(0.6, 0.3, 0.6)),
         new TrackedStowage.Box(false, new Vec3(0.4, 0.95, 1.9), new Vec3(0.35, 0.35, 0.5))
      ),
      "bmd4m",
      List.of(new TrackedStowage.Box(true, new Vec3(0.0, -0.95, 0.0), new Vec3(0.95, 0.2, 0.95))),
      "bmp2m",
      List.of(new TrackedStowage.Box(true, new Vec3(0.0, -0.98, 0.0), new Vec3(0.42, 0.18, 0.35))),
      "tos1a",
      List.of(new TrackedStowage.Box(true, new Vec3(0.02, 1.2, 0.02), new Vec3(1.2, 0.55, 2.15)))
   );
   private static final Map<String, List<TrackedStowage.Box>> BOXES_186 = Map.of(
      "cv9035",
      List.of(
         new TrackedStowage.Box(true, new Vec3(0.0, -0.95, 0.38), new Vec3(0.5, 0.18, 0.12)),
         new TrackedStowage.Box(false, new Vec3(1.4, 1.44, 0.2), new Vec3(0.2, 0.14, 0.4))
      ),
      "leclerc",
      List.of(
         new TrackedStowage.Box(true, new Vec3(0.0, 0.52, -1.7), new Vec3(0.95, 0.28, 0.65)),
         new TrackedStowage.Box(false, new Vec3(-0.5, 1.05, 2.1), new Vec3(0.42, 0.38, 0.45))
      )
   );

   private TrackedStowage() {
   }

   public static List<TrackedStowage.Box> ammunition(TrackedSpec spec) {
      return BOXES.getOrDefault(spec.entityId(), BOXES_145.getOrDefault(spec.entityId(), BOXES_186.getOrDefault(spec.entityId(), List.of())));
   }

   public static boolean vented(TrackedSpec spec) {
      return spec.entityId().equals("m1a2") || spec.entityId().equals("leclerc");
   }

   public static double tossShare(TrackedSpec spec, boolean turretBox) {
      String var2 = spec.entityId();

      return switch (var2) {
         case "t72a", "t72av", "t64b", "t64bv", "t64bm2", "t84oplot" -> 1.0;
         case "bmd4m" -> 0.6;
         case "leopard2a6", "leclerc" -> turretBox ? 0.0 : 0.6;
         case "m1a2", "tos1a" -> 0.0;
         default -> 0.3;
      };
   }

   public static Vec3 hullCentre(TrackedSpec spec) {
      List<TrackedStowage.Box> boxes = ammunition(spec);
      if (boxes.isEmpty()) {
         return null;
      } else {
         TrackedStowage.Box box = boxes.get(0);
         return box.turret() ? box.center().add(spec.turret().ring()) : box.center();
      }
   }

   public record Box(boolean turret, Vec3 center, Vec3 half) {
      public Box(boolean turret, Vec3 center, Vec3 half) {
         Objects.requireNonNull(center);
         Objects.requireNonNull(half);
         if (!(half.x() <= 0.0) && !(half.y() <= 0.0) && !(half.z() <= 0.0)) {
            this.turret = turret;
            this.center = center;
            this.half = half;
         } else {
            throw new IllegalArgumentException("Stowage box");
         }
      }
   }
}
