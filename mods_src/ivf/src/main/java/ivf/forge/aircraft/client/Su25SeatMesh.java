package ivf.forge.aircraft.client;

import ivf.forge.client.ForgeModelResources;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;

final class Su25SeatMesh {
   private static final Vec3 LOW = new Vec3(-0.45, 0.62, 2.92);
   private static final Vec3 HIGH = new Vec3(0.45, 2.33, 4.26);
   static final RenderAssembly.Material MATERIAL = new RenderAssembly.Material("ivf:textures/qmp/su25/su25_green.png", RenderAssembly.Pass.CUTOUT, false, false);

   private Su25SeatMesh() {
   }

   static boolean seat(Vec3 p) {
      return p.x() >= LOW.x() && p.x() <= HIGH.x() && p.y() >= LOW.y() && p.y() <= HIGH.y() && p.z() >= LOW.z() && p.z() <= HIGH.z();
   }

   static ObjModel model(ForgeModelResources resources) throws IOException {
      return Su25Model.body(resources);
   }

   static int mesh(ObjModel model, String name) {
      for (ObjModel.Mesh m : model.meshes()) {
         if (m.name().equals(name)) {
            return m.id();
         }
      }

      throw new IllegalStateException("Su-25 model has no " + name);
   }
}
