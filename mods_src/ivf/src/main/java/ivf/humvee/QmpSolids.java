package ivf.humvee;

import ivf.physics.geometry.ConvexPolyhedron;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class QmpSolids {
   private QmpSolids() {
   }

   static QmpSolids.Solid box(
      String mesh,
      String id,
      double ox,
      double oy,
      double oz,
      double ux,
      double uy,
      double uz,
      double vx,
      double vy,
      double vz,
      double wx,
      double wy,
      double wz
   ) {
      Vec3 o = new Vec3(ox, oy, oz);
      Vec3 u = new Vec3(ux, uy, uz);
      Vec3 v = new Vec3(vx, vy, vz);
      Vec3 w = new Vec3(wx, wy, wz);
      ArrayList<Vec3> vertices = new ArrayList<>(8);

      for (int a = 0; a < 2; a++) {
         for (int b = 0; b < 2; b++) {
            for (int c = 0; c < 2; c++) {
               vertices.add(o.add(u.multiply(a)).add(v.multiply(b)).add(w.multiply(c)));
            }
         }
      }

      return new QmpSolids.Solid(
         mesh,
         id,
         polyhedron(
            vertices, List.of(List.of(0, 1, 3, 2), List.of(4, 6, 7, 5), List.of(0, 4, 5, 1), List.of(2, 3, 7, 6), List.of(0, 2, 6, 4), List.of(1, 5, 7, 3))
         )
      );
   }

   static QmpSolids.Solid prism(String mesh, String id, double... d) {
      if (d.length != 12) {
         throw new IllegalArgumentException("prism: 3 points and a sweep");
      } else {
         Vec3 a = new Vec3(d[0], d[1], d[2]);
         Vec3 b = new Vec3(d[3], d[4], d[5]);
         Vec3 c = new Vec3(d[6], d[7], d[8]);
         Vec3 t = new Vec3(d[9], d[10], d[11]);
         return new QmpSolids.Solid(
            mesh,
            id,
            polyhedron(
               List.of(a, b, c, a.add(t), b.add(t), c.add(t)),
               List.of(List.of(0, 1, 2), List.of(3, 4, 5), List.of(0, 1, 4, 3), List.of(1, 2, 5, 4), List.of(2, 0, 3, 5))
            )
         );
      }
   }

   static QmpSolids.Solid plate(String mesh, String id, double... d) {
      int n = (d.length - 3) / 3;
      if (n >= 3 && d.length == 3 * n + 3) {
         Vec3 half = new Vec3(d[3 * n], d[3 * n + 1], d[3 * n + 2]);
         ArrayList<Vec3> vertices = new ArrayList<>(2 * n);

         for (int i = 0; i < n; i++) {
            vertices.add(new Vec3(d[3 * i], d[3 * i + 1], d[3 * i + 2]).subtract(half));
         }

         for (int i = 0; i < n; i++) {
            vertices.add(new Vec3(d[3 * i], d[3 * i + 1], d[3 * i + 2]).add(half));
         }

         ArrayList<List<Integer>> faces = new ArrayList<>();
         ArrayList<Integer> bottom = new ArrayList<>();
         ArrayList<Integer> top = new ArrayList<>();

         for (int i = 0; i < n; i++) {
            bottom.add(i);
            top.add(n + i);
         }

         faces.add(bottom);
         faces.add(top);

         for (int i = 0; i < n; i++) {
            faces.add(List.of(i, (i + 1) % n, n + (i + 1) % n, n + i));
         }

         return new QmpSolids.Solid(mesh, id, polyhedron(vertices, faces));
      } else {
         throw new IllegalArgumentException("plate: a polygon and an offset");
      }
   }

   static ConvexPolyhedron polyhedron(List<Vec3> vertices, List<List<Integer>> faces) {
      Vec3 centroid = Vec3.ZERO;

      for (Vec3 v : vertices) {
         centroid = centroid.add(v.multiply(1.0 / vertices.size()));
      }

      ArrayList<List<Integer>> oriented = new ArrayList<>(faces.size());

      for (List<Integer> face : faces) {
         Vec3 a = vertices.get(face.get(0));
         Vec3 b = vertices.get(face.get(1));
         Vec3 c = vertices.get(face.get(2));
         boolean outward = b.subtract(a).cross(c.subtract(a)).dot(a.subtract(centroid)) > 0.0;
         ArrayList<Integer> copy = new ArrayList<>(face);
         if (!outward) {
            Collections.reverse(copy);
         }

         oriented.add(copy);
      }

      return new ConvexPolyhedron(vertices, oriented);
   }

   record Solid(String mesh, String id, ConvexPolyhedron shape) {
   }
}
