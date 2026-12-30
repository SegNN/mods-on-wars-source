package ivf.render.model;

import ivf.physics.math.Vec3;
import java.util.List;
import java.util.Objects;

public record ObjModel(List<ObjModel.Mesh> meshes, List<String> materialLibraries, List<ObjModel.Diagnostic> diagnostics) {
   public ObjModel(List<ObjModel.Mesh> meshes, List<String> materialLibraries) {
      this(meshes, materialLibraries, List.of());
   }

   public ObjModel(List<ObjModel.Mesh> meshes, List<String> materialLibraries, List<ObjModel.Diagnostic> diagnostics) {
      meshes = List.copyOf(meshes);
      materialLibraries = List.copyOf(materialLibraries);
      diagnostics = List.copyOf(diagnostics);
      if (meshes.isEmpty()) {
         throw new IllegalArgumentException("Model has no faces");
      } else {
         for (int i = 0; i < meshes.size(); i++) {
            if (meshes.get(i).id() != i) {
               throw new IllegalArgumentException("Mesh IDs must be consecutive");
            }
         }

         this.meshes = meshes;
         this.materialLibraries = materialLibraries;
         this.diagnostics = diagnostics;
      }
   }

   public int triangleCount() {
      return this.meshes.stream().mapToInt(ObjModel.Mesh::triangleCount).sum();
   }

   public ObjModel.Bounds bounds() {
      return boundsOf(this.meshes.stream().flatMap(m -> m.vertices().stream()).map(ObjModel.Vertex::position).toList());
   }

   public static ObjModel.Bounds boundsOf(List<Vec3> points) {
      if (points.isEmpty()) {
         throw new IllegalArgumentException("Empty bounds");
      } else {
         double ax = Double.POSITIVE_INFINITY;
         double ay = ax;
         double az = ax;
         double bx = -ax;
         double by = bx;
         double bz = bx;

         for (Vec3 p : points) {
            ax = Math.min(ax, p.x());
            ay = Math.min(ay, p.y());
            az = Math.min(az, p.z());
            bx = Math.max(bx, p.x());
            by = Math.max(by, p.y());
            bz = Math.max(bz, p.z());
         }

         return new ObjModel.Bounds(new Vec3(ax, ay, az), new Vec3(bx, by, bz));
      }
   }

   public record Bounds(Vec3 min, Vec3 max) {
      public Bounds(Vec3 min, Vec3 max) {
         if (!(min.x() > max.x()) && !(min.y() > max.y()) && !(min.z() > max.z())) {
            this.min = min;
            this.max = max;
         } else {
            throw new IllegalArgumentException("Bounds");
         }
      }

      public Vec3 center() {
         return this.min.add(this.max).multiply(0.5);
      }

      public Vec3 size() {
         return this.max.subtract(this.min);
      }
   }

   public record Diagnostic(int line, String message) {
   }

   public record Mesh(int id, String name, String material, List<ObjModel.Vertex> vertices, ObjModel.Bounds bounds) {
      public Mesh(int id, String name, String material, List<ObjModel.Vertex> vertices, ObjModel.Bounds bounds) {
         if (id >= 0 && name != null && !name.isBlank()) {
            Objects.requireNonNull(material);
            Objects.requireNonNull(bounds);
            vertices = List.copyOf(vertices);
            if (!vertices.isEmpty() && vertices.size() % 3 == 0) {
               this.id = id;
               this.name = name;
               this.material = material;
               this.vertices = vertices;
               this.bounds = bounds;
            } else {
               throw new IllegalArgumentException("Triangle list required");
            }
         } else {
            throw new IllegalArgumentException("Mesh identity");
         }
      }

      public int triangleCount() {
         return this.vertices.size() / 3;
      }
   }

   public record Vertex(Vec3 position, Vec3 normal, double u, double v) {
      public Vertex(Vec3 position, Vec3 normal, double u, double v) {
         Objects.requireNonNull(position);
         Objects.requireNonNull(normal);
         if (Double.isFinite(u) && Double.isFinite(v) && !(Math.abs(normal.length() - 1.0) > 1.0E-8)) {
            this.position = position;
            this.normal = normal;
            this.u = u;
            this.v = v;
         } else {
            throw new IllegalArgumentException("Invalid vertex");
         }
      }
   }
}
