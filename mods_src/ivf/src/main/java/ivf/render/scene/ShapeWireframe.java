package ivf.render.scene;

import ivf.physics.geometry.ConvexPolyhedron;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public final class ShapeWireframe {
   private static final int CIRCLE_SEGMENTS = 32;

   private ShapeWireframe() {
   }

   public static List<ShapeWireframe.Edge> compile(List<ShapeChild> shapes) {
      LinkedHashSet<ShapeWireframe.Edge> result = new LinkedHashSet<>();

      for (ShapeChild child : shapes) {
         for (ShapeWireframe.Edge edge : edges(child.shape())) {
            Vec3 a = child.position().add(child.rotation().rotate(edge.start()));
            Vec3 b = child.position().add(child.rotation().rotate(edge.end()));
            result.add(compare(a, b) <= 0 ? new ShapeWireframe.Edge(a, b) : new ShapeWireframe.Edge(b, a));
         }
      }

      return List.copyOf(result);
   }

   private static int compare(Vec3 a, Vec3 b) {
      int x = Double.compare(a.x(), b.x());
      if (x != 0) {
         return x;
      } else {
         int y = Double.compare(a.y(), b.y());
         return y != 0 ? y : Double.compare(a.z(), b.z());
      }
   }

   private static List<ShapeWireframe.Edge> edges(ShapeSpec shape) {
      ArrayList<ShapeWireframe.Edge> result = new ArrayList<>();
      if (shape instanceof ConvexPolyhedron poly) {
         for (List<Integer> face : poly.faces()) {
            for (int i = 0; i < face.size(); i++) {
               result.add(new ShapeWireframe.Edge(poly.vertices().get(face.get(i)), poly.vertices().get(face.get((i + 1) % face.size()))));
            }
         }
      } else if (shape instanceof ShapeSpec.Box box) {
         Vec3 h = box.halfExtents();
         Vec3[] corners = new Vec3[8];

         for (int i = 0; i < 8; i++) {
            corners[i] = new Vec3((i & 1) == 0 ? -h.x() : h.x(), (i & 2) == 0 ? -h.y() : h.y(), (i & 4) == 0 ? -h.z() : h.z());
         }

         for (int i = 0; i < 8; i++) {
            for (int bit : new int[]{1, 2, 4}) {
               if ((i & bit) == 0) {
                  result.add(new ShapeWireframe.Edge(corners[i], corners[i | bit]));
               }
            }
         }
      } else if (shape instanceof ShapeSpec.Cylinder cylinder) {
         for (int i = 0; i < 32; i++) {
            double a = (Math.PI * 2) * i / 32.0;
            double b = (Math.PI * 2) * (i + 1) / 32.0;
            Vec3 bottom = new Vec3(cylinder.radius() * Math.cos(a), -cylinder.halfHeight(), cylinder.radius() * Math.sin(a));
            Vec3 top = new Vec3(bottom.x(), cylinder.halfHeight(), bottom.z());
            result.add(new ShapeWireframe.Edge(bottom, new Vec3(cylinder.radius() * Math.cos(b), bottom.y(), cylinder.radius() * Math.sin(b))));
            result.add(new ShapeWireframe.Edge(top, new Vec3(cylinder.radius() * Math.cos(b), top.y(), cylinder.radius() * Math.sin(b))));
            if (i % 8 == 0) {
               result.add(new ShapeWireframe.Edge(bottom, top));
            }
         }
      } else {
         if (!(shape instanceof ShapeSpec.Sphere sphere)) {
            throw new IllegalArgumentException("Unknown outline shape: " + shape);
         }

         for (int axis = 0; axis < 3; axis++) {
            for (int ix = 0; ix < 32; ix++) {
               result.add(
                  new ShapeWireframe.Edge(
                     circle(sphere.radius(), axis, (Math.PI * 2) * ix / 32.0), circle(sphere.radius(), axis, (Math.PI * 2) * (ix + 1) / 32.0)
                  )
               );
            }
         }
      }

      return result;
   }

   private static Vec3 circle(double r, int axis, double angle) {
      double a = r * Math.cos(angle);
      double b = r * Math.sin(angle);
      return axis == 0 ? new Vec3(0.0, a, b) : (axis == 1 ? new Vec3(a, 0.0, b) : new Vec3(a, b, 0.0));
   }

   public record Edge(Vec3 start, Vec3 end) {
   }
}
