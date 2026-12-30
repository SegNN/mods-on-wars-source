package ivf.render.model;

import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;

public record SplitLimbMesh(List<ObjModel.Vertex> upper, List<ObjModel.Vertex> lower) {
   public SplitLimbMesh(List<ObjModel.Vertex> upper, List<ObjModel.Vertex> lower) {
      upper = List.copyOf(upper);
      lower = List.copyOf(lower);
      this.upper = upper;
      this.lower = lower;
   }

   public static SplitLimbMesh split(List<ObjModel.Vertex> quads, double cut) {
      return split(quads, cut, true);
   }

   public static SplitLimbMesh split(List<ObjModel.Vertex> quads, double cut, boolean caps) {
      if (quads.size() % 4 == 0 && Double.isFinite(cut)) {
         ArrayList<ObjModel.Vertex> upper = new ArrayList<>();
         ArrayList<ObjModel.Vertex> lower = new ArrayList<>();

         for (int i = 0; i < quads.size(); i += 4) {
            List<ObjModel.Vertex> face = quads.subList(i, i + 4);
            append(upper, clip(face, cut, true));
            append(lower, clip(face, cut, false));
            if (caps && Math.abs(face.get(0).normal().y()) > 0.99) {
               double y = face.get(0).position().y();
               if (y > cut) {
                  for (ObjModel.Vertex v : face) {
                     upper.add(new ObjModel.Vertex(new Vec3(v.position().x(), cut, v.position().z()), v.normal(), v.u(), v.v()));
                  }
               }

               if (y < cut) {
                  for (ObjModel.Vertex v : face) {
                     lower.add(new ObjModel.Vertex(new Vec3(v.position().x(), cut, v.position().z()), v.normal(), v.u(), v.v()));
                  }
               }
            }
         }

         return new SplitLimbMesh(upper, lower);
      } else {
         throw new IllegalArgumentException("Limb quads");
      }
   }

   private static List<ObjModel.Vertex> clip(List<ObjModel.Vertex> face, double cut, boolean upper) {
      ArrayList<ObjModel.Vertex> result = new ArrayList<>();
      ObjModel.Vertex previous = face.get(face.size() - 1);
      boolean before = upper ? previous.position().y() <= cut : previous.position().y() >= cut;

      for (ObjModel.Vertex current : face) {
         boolean inside = upper ? current.position().y() <= cut : current.position().y() >= cut;
         if (inside != before) {
            double t = (cut - previous.position().y()) / (current.position().y() - previous.position().y());
            result.add(
               new ObjModel.Vertex(
                  previous.position().lerp(current.position(), t),
                  current.normal(),
                  previous.u() + (current.u() - previous.u()) * t,
                  previous.v() + (current.v() - previous.v()) * t
               )
            );
         }

         if (inside) {
            result.add(current);
         }

         previous = current;
         before = inside;
      }

      return result;
   }

   private static void append(List<ObjModel.Vertex> target, List<ObjModel.Vertex> polygon) {
      if (!polygon.isEmpty()) {
         if (polygon.size() != 4) {
            throw new IllegalArgumentException("Non-rectangular limb face");
         } else {
            target.addAll(polygon);
         }
      }
   }
}
