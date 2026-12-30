package ivf.render.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

public final class MeshBatcher {
   private MeshBatcher() {
   }

   public static ObjModel batch(ObjModel source, Function<ObjModel.Mesh, String> group) {
      Map<String, List<ObjModel.Mesh>> groups = new LinkedHashMap<>();
      Map<Integer, String> keys = new HashMap<>();

      for (ObjModel.Mesh mesh : source.meshes()) {
         String key = group.apply(mesh);
         if (key != null) {
            if (key.isBlank()) {
               throw new IllegalArgumentException("Batch group");
            }

            keys.put(mesh.id(), key);
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(mesh);
         }
      }

      Set<String> emitted = new HashSet<>();
      List<ObjModel.Mesh> output = new ArrayList<>();

      for (ObjModel.Mesh meshx : source.meshes()) {
         String key = keys.get(meshx.id());
         if (key == null) {
            output.add(new ObjModel.Mesh(output.size(), meshx.name(), meshx.material(), meshx.vertices(), meshx.bounds()));
         } else if (emitted.add(key)) {
            ArrayList<ObjModel.Vertex> vertices = new ArrayList<>();

            for (ObjModel.Mesh member : groups.get(key)) {
               vertices.addAll(member.vertices());
            }

            output.add(
               new ObjModel.Mesh(output.size(), key, meshx.material(), vertices, ObjModel.boundsOf(vertices.stream().map(ObjModel.Vertex::position).toList()))
            );
         }
      }

      return new ObjModel(output, source.materialLibraries(), source.diagnostics());
   }
}
