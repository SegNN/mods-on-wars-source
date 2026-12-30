package ivf.forge.client;

import ivf.humvee.HumveeDamage;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class InspectionComponents {
   private static final Map<String, ObjModel.Mesh> CACHE = new HashMap<>();

   static ObjModel.Mesh module(HumveeDamage.Part part) {
      return CACHE.computeIfAbsent(part.name(), key -> build(key));
   }

   static ObjModel.Mesh ammunition(boolean missile) {
      return CACHE.computeIfAbsent(missile ? "missile" : "box", InspectionComponents::build);
   }

   private static ObjModel.Mesh build(String kind) {
      InspectionComponents.Builder b = new InspectionComponents.Builder();
      switch (kind) {
         case "ENGINE":
            b.box(0.0, -0.38, 0.0, 0.62, 0.46, 0.68, 0.0);
            b.box(0.0, -0.87, 0.0, 0.51, 0.12, 0.6, 0.0);

            for (int side : new int[]{-1, 1}) {
               b.box(side * 0.46, 0.25, 0.0, 0.29, 0.29, 0.78, side * -0.42);
               b.box(side * 0.68, 0.5, 0.0, 0.19, 0.13, 0.8, side * -0.42);

               for (int i = 0; i < 4; i++) {
                  b.box(side * 0.7, 0.69, -0.6 + i * 0.4, 0.18, 0.07, 0.11, side * -0.42);
               }
            }

            b.box(0.0, 0.56, 0.0, 0.22, 0.18, 0.56, 0.0);
            b.box(0.0, 0.79, -0.27, 0.23, 0.08, 0.3, 0.0);
            b.cylinderZ(0.0, -0.51, 0.79, 0.34, 0.2, 12);
            b.cylinderZ(0.4, -0.1, 0.79, 0.15, 0.2, 10);
            b.cylinderZ(-0.42, -0.1, 0.79, 0.15, 0.2, 10);
            b.cylinderZ(0.0, -0.51, -0.85, 0.36, 0.14, 12);
            break;
         case "TRANSMISSION":
            b.cylinderZ(0.0, 0.0, 0.54, 0.82, 0.44, 12);
            b.box(0.0, -0.03, -0.08, 0.57, 0.49, 0.42, 0.0);

            for (int i = 0; i < 4; i++) {
               b.box(0.0, -0.03, -0.37 + i * 0.19, 0.64, 0.56, 0.045, 0.0);
            }

            b.cylinderZ(0.0, 0.0, -0.66, 0.31, 0.27, 10);
            b.cylinderZ(0.0, 0.0, -0.93, 0.15, 0.06, 8);
            break;
         case "FUEL":
            b.box(0.0, 0.0, 0.0, 0.89, 0.68, 0.83, 0.0);
            b.box(0.0, 0.74, 0.0, 0.75, 0.06, 0.69, 0.0);
            b.box(0.0, -0.74, 0.0, 0.75, 0.06, 0.69, 0.0);

            for (double z : new double[]{-0.5, 0.5}) {
               b.box(0.0, 0.84, z, 0.93, 0.045, 0.09, 0.0);
               b.box(-0.94, 0.0, z, 0.045, 0.81, 0.09, 0.0);
               b.box(0.94, 0.0, z, 0.045, 0.81, 0.09, 0.0);
            }

            b.cylinderZ(0.58, 0.58, 0.91, 0.19, 0.08, 10);
            break;
         case "missile":
            b.cylinderZ(0.0, 0.0, 0.0, 0.75, 0.91, 12);
            b.cylinderZ(0.0, 0.0, 0.94, 0.84, 0.04, 12);
            b.cylinderZ(0.0, 0.0, -0.94, 0.84, 0.04, 12);

            for (double z : new double[]{-0.6, 0.6}) {
               b.box(0.0, -0.82, z, 0.88, 0.08, 0.1, 0.0);
            }
            break;
         default:
            b.box(0.0, -0.09, 0.0, 0.9, 0.78, 0.87, 0.0);
            b.box(0.0, 0.73, 0.0, 0.97, 0.08, 0.95, 0.0);
            b.box(-0.42, 0.89, 0.0, 0.06, 0.09, 0.14, 0.0);
            b.box(0.42, 0.89, 0.0, 0.06, 0.09, 0.14, 0.0);
            b.box(0.0, 0.96, 0.0, 0.42, 0.025, 0.06, 0.0);
            b.box(0.0, 0.36, 0.94, 0.12, 0.2, 0.045, 0.0);
      }

      ObjModel.Mesh result = new ObjModel.Mesh(0, kind, "", b.vertices, ObjModel.boundsOf(b.vertices.stream().map(ObjModel.Vertex::position).toList()));
      ObjModel.Bounds bounds = result.bounds();
      if (!(bounds.min().x() < -1.001)
         && !(bounds.min().y() < -1.001)
         && !(bounds.min().z() < -1.001)
         && !(bounds.max().x() > 1.001)
         && !(bounds.max().y() > 1.001)
         && !(bounds.max().z() > 1.001)) {
         return result;
      } else {
         throw new IllegalStateException("Inspection component exceeds module bounds: " + kind);
      }
   }

   private static final class Builder {
      final List<ObjModel.Vertex> vertices = new ArrayList<>();

      void tri(Vec3 a, Vec3 b, Vec3 c) {
         Vec3 n = b.subtract(a).cross(c.subtract(a)).normalized();

         for (Vec3 p : List.of(a, b, c)) {
            this.vertices.add(new ObjModel.Vertex(p, n, 0.0, 0.0));
         }
      }

      void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
         this.tri(a, b, c);
         this.tri(a, c, d);
      }

      void box(double x, double y, double z, double hx, double hy, double hz, double angle) {
         Quat rotation = Quat.axisAngle(Vec3.Z, angle);
         Vec3[] points = new Vec3[8];
         double[][] p = new double[][]{
            {-1.0, -1.0, -1.0}, {1.0, -1.0, -1.0}, {1.0, 1.0, -1.0}, {-1.0, 1.0, -1.0}, {-1.0, -1.0, 1.0}, {1.0, -1.0, 1.0}, {1.0, 1.0, 1.0}, {-1.0, 1.0, 1.0}
         };

         for (int i = 0; i < 8; i++) {
            points[i] = rotation.rotate(new Vec3(p[i][0] * hx, p[i][1] * hy, p[i][2] * hz)).add(new Vec3(x, y, z));
         }

         int[][] faces = new int[][]{{0, 3, 2, 1}, {4, 5, 6, 7}, {0, 4, 7, 3}, {1, 2, 6, 5}, {3, 7, 6, 2}, {0, 1, 5, 4}};

         for (int[] f : faces) {
            this.quad(points[f[0]], points[f[1]], points[f[2]], points[f[3]]);
         }
      }

      void cylinderZ(double x, double y, double z, double r, double half, int segments) {
         Vec3 front = new Vec3(x, y, z + half);
         Vec3 back = new Vec3(x, y, z - half);

         for (int i = 0; i < segments; i++) {
            double a = i * Math.PI * 2.0 / segments;
            double b = (i + 1) * Math.PI * 2.0 / segments;
            Vec3 af = new Vec3(x + r * Math.cos(a), y + r * Math.sin(a), z + half);
            Vec3 bf = new Vec3(x + r * Math.cos(b), y + r * Math.sin(b), z + half);
            Vec3 ab = new Vec3(af.x(), af.y(), z - half);
            Vec3 bb = new Vec3(bf.x(), bf.y(), z - half);
            this.quad(ab, bb, bf, af);
            this.tri(front, af, bf);
            this.tri(back, bb, ab);
         }
      }
   }
}
