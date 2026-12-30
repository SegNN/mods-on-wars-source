package ivf.forge.client.particle;

import ivf.render.model.ObjModel;
import java.util.IdentityHashMap;
import java.util.Map;

final class SourceParticleGeometry {
   private static final Map<ObjModel, SourceParticleGeometry> CACHE = new IdentityHashMap<>();
   final double[] values;
   final int vertices;

   static SourceParticleGeometry get(ObjModel model) {
      return CACHE.computeIfAbsent(model, SourceParticleGeometry::new);
   }

   static void clear() {
      CACHE.clear();
   }

   private SourceParticleGeometry(ObjModel model) {
      this.vertices = model.meshes().stream().mapToInt(m -> m.vertices().size()).sum();
      this.values = new double[this.vertices * 8];
      int i = 0;

      for (ObjModel.Mesh mesh : model.meshes()) {
         for (ObjModel.Vertex v : mesh.vertices()) {
            this.values[i++] = v.position().x();
            this.values[i++] = v.position().y();
            this.values[i++] = v.position().z();
            this.values[i++] = v.normal().x();
            this.values[i++] = v.normal().y();
            this.values[i++] = v.normal().z();
            this.values[i++] = (float)v.u();
            this.values[i++] = (float)v.v();
         }
      }
   }
}
