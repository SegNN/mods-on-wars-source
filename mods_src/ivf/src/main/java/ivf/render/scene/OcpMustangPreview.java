package ivf.render.scene;

import ivf.physics.body.BodyHandle;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Set;

public final class OcpMustangPreview {
   public static final String MODEL = "ivf:objmodels/ocp/fordmustang69.obj";
   public static final String TEXTURE = "ivf:textures/ocp/fordmustang69_red.png";
   private static final Set<String> GLASS_MESHES = Set.of("windshield_interior", "$door_r_wlndow", "$door_l_wlndow");

   private OcpMustangPreview() {
   }

   public static RenderAssembly assembly(ObjModel model, BodyHandle body) {
      ArrayList<RenderAssembly.Binding> bindings = new ArrayList<>();

      for (ObjModel.Mesh mesh : model.meshes()) {
         String name = mesh.name().toLowerCase(Locale.ROOT);
         if (!name.startsWith("#") && !name.startsWith("cube_")) {
            boolean glass = GLASS_MESHES.contains(name);
            RenderAssembly.Material material = new RenderAssembly.Material(
               "ivf:textures/ocp/fordmustang69_red.png", glass ? RenderAssembly.Pass.TRANSLUCENT : RenderAssembly.Pass.CUTOUT, false, glass
            );
            bindings.add(new RenderAssembly.Binding(model, mesh.id(), body, Vec3.ZERO, Quat.IDENTITY, 1.0, material));
         }
      }

      return new RenderAssembly(bindings);
   }
}
