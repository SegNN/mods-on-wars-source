package ivf.humvee;

import ivf.render.model.MeshBatcher;
import ivf.render.model.ObjModel;
import java.util.Set;
import java.util.stream.Collectors;

public final class HumveeVariantVisual {
   private HumveeVariantVisual() {
   }

   public static ObjModel model(ObjModel source, HumveeVariant variant) {
      Set<String> panels = variant.panels().stream().map(HumveeSpec.Panel::mesh).collect(Collectors.toSet());
      String family = variant.family();
      return MeshBatcher.batch(
         GlassVisual.separate(source, variant),
         mesh -> {
            String kit = kit(family, mesh.name());
            if (kit != null) {
               return kit + panels.stream().filter(p -> mesh.name().endsWith("_" + p)).map(p -> "@" + p).findFirst().orElse("");
            } else if (GlassVisual.pane(mesh.name()) >= 0) {
               return mesh.name();
            } else {
               boolean own = variant.bike() && (mesh.name().equals("fork_lower") || mesh.name().equals("swingarm"))
                  || !variant.custom() && HumveeCabinVisual.lever(mesh.name()) != null;
               if (mesh.name().startsWith("turr_hact") && variant.armed()) {
                  return null;
               } else {
                  return mesh.name().startsWith("#")
                     ? null
                     : (
                        !own && !panels.contains(mesh.name()) && !mesh.name().startsWith("wheel_") && !mesh.name().equals(variant.steeringMesh())
                           ? "body"
                           : mesh.name()
                     );
               }
            }
         }
      );
   }

   private static String kit(String family, String object) {
      for (VehicleKit kit : VehicleKit.values()) {
         if (kit.meshes(family).contains(object)) {
            return kit.batchName();
         }
      }

      return null;
   }
}
