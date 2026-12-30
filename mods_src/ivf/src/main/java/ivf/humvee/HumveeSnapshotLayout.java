package ivf.humvee;

import ivf.physics.mass.MassProperties;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.WheelMount;
import ivf.physics.vehicle.WheeledVehicleDefinition;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class HumveeSnapshotLayout {
   public static final List<HumveeSnapshotLayout.Part> PARTS = build(HumveeVariant.M1167);
   private static final Map<HumveeVariant, List<HumveeSnapshotLayout.Part>> PARTS_BY_VARIANT = new EnumMap<>(HumveeVariant.class);
   private static final Map<HumveeSnapshotLayout.Key, List<String>> IDS = new LinkedHashMap<>(128, 0.75F, true);
   private static final Map<HumveeVariant, List<HumveeSnapshotLayout.Part>> LOOSE_BY_VARIANT = new EnumMap<>(HumveeVariant.class);
   private static final Map<HumveeSnapshotLayout.Key, List<String>> LOOSE_IDS = new LinkedHashMap<>(128, 0.75F, true);

   private HumveeSnapshotLayout() {
   }

   private static List<HumveeSnapshotLayout.Part> build(HumveeVariant variant) {
      WheeledVehicleDefinition d = HumveeSpec.definition("layout", variant);
      ArrayList<HumveeSnapshotLayout.Part> parts = new ArrayList<>();
      parts.add(new HumveeSnapshotLayout.Part("/chassis", MassProperties.from(d.fixedParts().stream().map(p -> p.material()).toList()).center()));

      for (WheelMount wheel : d.wheels()) {
         String base = "/wheel/" + wheel.id();
         parts.add(new HumveeSnapshotLayout.Part(base, Vec3.ZERO));
         if (wheel.steering() != null) {
            parts.add(
               new HumveeSnapshotLayout.Part(
                  base + "/carriage", MassProperties.from(wheel.steering().carriageParts().stream().map(p -> p.material()).toList()).center()
               )
            );
            parts.add(
               new HumveeSnapshotLayout.Part(
                  base + "/knuckle", MassProperties.from(wheel.steering().knuckleParts().stream().map(p -> p.material()).toList()).center()
               )
            );
         }
      }

      for (HumveeSpec.Panel panel : variant.panels()) {
         parts.add(
            new HumveeSnapshotLayout.Part(
               "/panel/" + panel.mesh(), MassProperties.from(HumveeSpec.panelParts(panel, variant).stream().map(p -> p.material()).toList()).center()
            )
         );
      }

      return List.copyOf(parts);
   }

   public static synchronized List<String> ids(UUID uuid) {
      return ids(uuid, HumveeVariant.M1167);
   }

   public static synchronized List<HumveeSnapshotLayout.Part> parts(HumveeVariant variant) {
      return PARTS_BY_VARIANT.computeIfAbsent(variant, HumveeSnapshotLayout::build);
   }

   public static synchronized List<HumveeSnapshotLayout.Part> loose(HumveeVariant variant) {
      return LOOSE_BY_VARIANT.computeIfAbsent(
         variant,
         v -> !v.armed()
            ? List.of()
            : List.of(HumveeDamage.Part.GUN, HumveeDamage.Part.TURRET)
               .stream()
               .map(
                  part -> new HumveeSnapshotLayout.Part(
                     "/chassis/detached/" + part.id,
                     MassProperties.from(HumveeRig.detachedWeaponPieces(v, part).stream().map(p -> p.material()).toList()).center()
                  )
               )
               .toList()
      );
   }

   public static synchronized List<String> looseIds(UUID uuid, HumveeVariant variant) {
      HumveeSnapshotLayout.Key key = new HumveeSnapshotLayout.Key(uuid, variant);
      List<String> ids = LOOSE_IDS.get(key);
      if (ids != null) {
         return ids;
      } else {
         String base = "humvee/" + uuid;
         ids = loose(variant).stream().map(p -> base + p.suffix()).toList();
         LOOSE_IDS.put(key, ids);
         if (LOOSE_IDS.size() > 256) {
            LOOSE_IDS.remove(LOOSE_IDS.keySet().iterator().next());
         }

         return ids;
      }
   }

   public static synchronized List<String> ids(UUID uuid, HumveeVariant variant) {
      HumveeSnapshotLayout.Key key = new HumveeSnapshotLayout.Key(uuid, variant);
      List<String> ids = IDS.get(key);
      if (ids != null) {
         return ids;
      } else {
         String base = "humvee/" + uuid;
         ids = parts(variant).stream().map(p -> base + p.suffix()).toList();
         IDS.put(key, ids);
         if (IDS.size() > 256) {
            IDS.remove(IDS.keySet().iterator().next());
         }

         return ids;
      }
   }

   private record Key(UUID uuid, HumveeVariant variant) {
   }

   public record Part(String suffix, Vec3 center) {
   }
}
