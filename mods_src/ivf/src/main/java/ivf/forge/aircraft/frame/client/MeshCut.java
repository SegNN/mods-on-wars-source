package ivf.forge.aircraft.frame.client;

import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import java.util.ArrayList;
import java.util.List;

public final class MeshCut {
   private MeshCut() {
   }

   public static List<MeshCut.Plane> box(Vec3 low, Vec3 high) {
      ArrayList<MeshCut.Plane> out = new ArrayList<>();
      side(out, Vec3.X, low.x(), high.x());
      side(out, Vec3.Y, low.y(), high.y());
      side(out, Vec3.Z, low.z(), high.z());
      return List.copyOf(out);
   }

   private static void side(List<MeshCut.Plane> out, Vec3 axis, double low, double high) {
      if (high < 1000000.0) {
         out.add(new MeshCut.Plane(axis, high));
      }

      if (low > -1000000.0) {
         out.add(new MeshCut.Plane(axis.multiply(-1.0), -low));
      }
   }

   public static List<ObjModel.Vertex> inside(List<ObjModel.Vertex> v, List<MeshCut.Plane> region) {
      for (MeshCut.Plane p : region) {
         v = half(v, p);
      }

      return v;
   }

   public static List<ObjModel.Vertex> outside(List<ObjModel.Vertex> v, List<MeshCut.Plane> region) {
      ArrayList<ObjModel.Vertex> out = new ArrayList<>();

      for (MeshCut.Plane p : region) {
         out.addAll(half(v, p.other()));
         v = half(v, p);
      }

      return out;
   }

   public static ObjModel model(ObjModel.Mesh source, List<ObjModel.Vertex> v) {
      return v.isEmpty()
         ? null
         : new ObjModel(
            List.of(new ObjModel.Mesh(0, source.name(), source.material(), v, ObjModel.boundsOf(v.stream().map(ObjModel.Vertex::position).toList()))),
            List.of()
         );
   }

   private static List<ObjModel.Vertex> half(List<ObjModel.Vertex> v, MeshCut.Plane plane) {
      ArrayList<ObjModel.Vertex> out = new ArrayList<>(v.size());
      ArrayList<ObjModel.Vertex> poly = new ArrayList<>(4);

      for (int t = 0; t + 2 < v.size(); t += 3) {
         double a = plane.over(v.get(t).position());
         double b = plane.over(v.get(t + 1).position());
         double c = plane.over(v.get(t + 2).position());
         if (a <= 0.0 && b <= 0.0 && c <= 0.0) {
            out.add(v.get(t));
            out.add(v.get(t + 1));
            out.add(v.get(t + 2));
         } else if (!(a >= 0.0) || !(b >= 0.0) || !(c >= 0.0)) {
            poly.clear();

            for (int i = 0; i < 3; i++) {
               ObjModel.Vertex p = v.get(t + i);
               ObjModel.Vertex q = v.get(t + (i + 1) % 3);
               double x = i == 0 ? a : (i == 1 ? b : c);
               double y = i == 0 ? b : (i == 1 ? c : a);
               if (x <= 0.0) {
                  poly.add(p);
               }

               if (x < 0.0 && y > 0.0 || x > 0.0 && y < 0.0) {
                  poly.add(between(p, q, x / (x - y)));
               }
            }

            for (int i = 1; i + 1 < poly.size(); i++) {
               Vec3 px = poly.get(0).position();
               if (!(poly.get(i).position().subtract(px).cross(poly.get(i + 1).position().subtract(px)).length() < 1.0E-9)) {
                  out.add(poly.get(0));
                  out.add(poly.get(i));
                  out.add(poly.get(i + 1));
               }
            }
         }
      }

      return out;
   }

   private static ObjModel.Vertex between(ObjModel.Vertex a, ObjModel.Vertex b, double t) {
      Vec3 n = a.normal().add(b.normal().subtract(a.normal()).multiply(t));
      return new ObjModel.Vertex(
         a.position().add(b.position().subtract(a.position()).multiply(t)),
         n.length() < 1.0E-6 ? a.normal() : n.normalized(),
         a.u() + (b.u() - a.u()) * t,
         a.v() + (b.v() - a.v()) * t
      );
   }

   public record Plane(Vec3 normal, double limit) {
      double over(Vec3 p) {
         return this.normal.dot(p) - this.limit;
      }

      MeshCut.Plane other() {
         return new MeshCut.Plane(this.normal.multiply(-1.0), -this.limit);
      }
   }
}
