package ivf.humvee;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import java.util.ArrayList;
import java.util.List;

public final class BentLimb {
   public static final double ELBOW = 4.0;
   public static final double ELBOW_HALF = 1.5;
   public static final double WRIST = 8.0;
   public static final double[] ARM = new double[]{2.5, 5.5, 8.0};
   public static final double[] LEG = new double[]{6.0};
   public static final double ARM_TOP = -2.0;
   public static final double LEG_TOP = 0.0;

   private BentLimb() {
   }

   public static List<BentLimb.Vertex> cut(List<ObjModel.Vertex> quads, double[] cuts) {
      if (quads.size() % 4 != 0) {
         throw new IllegalArgumentException("Limb quads");
      } else {
         ArrayList<BentLimb.Vertex> out = new ArrayList<>(quads.size() * 2);

         for (int i = 0; i < quads.size(); i += 4) {
            List<ObjModel.Vertex> rest = quads.subList(i, i + 4).stream().map(v -> snapped(v, cuts)).toList();
            double y = rest.get(0).position().y();
            boolean flat = rest.stream().allMatch(v -> v.position().y() == y);

            for (int p = 0; p <= cuts.length && !rest.isEmpty(); p++) {
               double top = p > 0 ? cuts[p - 1] : Double.NaN;
               double bottom = p < cuts.length ? cuts[p] : Double.NaN;
               List<ObjModel.Vertex> piece = p < cuts.length ? clip(rest, bottom, true) : rest;
               if (p < cuts.length) {
                  rest = clip(rest, bottom, false);
               }

               if (piece.size() > 2 && (flat || !piece.stream().allMatch(v -> v.position().y() == bottom))) {
                  emit(out, piece, p, top, bottom);
               }
            }
         }

         return List.copyOf(out);
      }
   }

   private static void emit(List<BentLimb.Vertex> out, List<ObjModel.Vertex> polygon, int piece, double top, double bottom) {
      int n = polygon.size();

      for (int i = 1; i + 1 < n; i += 2) {
         for (int k : new int[]{0, i, i + 1, Math.min(i + 2, n - 1)}) {
            ObjModel.Vertex v = polygon.get(k);
            double y = v.position().y();
            out.add(new BentLimb.Vertex(v.position(), v.normal(), v.u(), v.v(), piece, y == top ? piece - 1 : (y == bottom ? piece : -1)));
         }
      }
   }

   private static ObjModel.Vertex snapped(ObjModel.Vertex v, double[] cuts) {
      for (double cut : cuts) {
         if (Math.abs(v.position().y() - cut) < 0.001) {
            return new ObjModel.Vertex(new Vec3(v.position().x(), cut, v.position().z()), v.normal(), v.u(), v.v());
         }
      }

      return v;
   }

   private static List<ObjModel.Vertex> clip(List<ObjModel.Vertex> face, double cut, boolean upper) {
      ArrayList<ObjModel.Vertex> out = new ArrayList<>();
      if (face.isEmpty()) {
         return out;
      } else {
         ObjModel.Vertex before = face.get(face.size() - 1);
         boolean was = inside(before, cut, upper);

         for (ObjModel.Vertex now : face) {
            boolean is = inside(now, cut, upper);
            if (is != was) {
               double t = (cut - before.position().y()) / (now.position().y() - before.position().y());
               Vec3 at = before.position().lerp(now.position(), t);
               out.add(
                  new ObjModel.Vertex(
                     new Vec3(at.x(), cut, at.z()), now.normal(), before.u() + (now.u() - before.u()) * t, before.v() + (now.v() - before.v()) * t
                  )
               );
            }

            if (is) {
               out.add(now);
            }

            before = now;
            was = is;
         }

         return out;
      }
   }

   private static boolean inside(ObjModel.Vertex v, double cut, boolean upper) {
      return upper ? v.position().y() <= cut : v.position().y() > cut;
   }

   public record Frames(Vec3[] origin, Quat[] turn, double[] from, double[] scale) {
      public static BentLimb.Frames of(HumveeDriverPose.Bone b, boolean arm) {
         double upper = b.elbow().subtract(b.start()).length() / 6.0;
         if (arm) {
            Vec3 above = b.elbow().subtract(b.upper().rotate(Vec3.Y).multiply(1.5 * upper));
            Vec3 below = b.elbow().add(b.lower().rotate(Vec3.Y).multiply(1.5));
            Vec3 across = below.subtract(above);
            Quat half = b.upper().slerp(b.lower(), 0.5);
            double length = across.length();
            if (length > 0.001) {
               half = onto(half.rotate(Vec3.Y), across.multiply(1.0 / length)).multiply(half);
            }

            return new BentLimb.Frames(
               new Vec3[]{b.start(), above, below, b.wrist()},
               new Quat[]{b.upper(), half, b.lower(), b.hand()},
               new double[]{-2.0, BentLimb.ARM[0], BentLimb.ARM[1], BentLimb.ARM[2]},
               new double[]{upper, length / 3.0, 1.0, 1.0}
            );
         } else {
            return new BentLimb.Frames(
               new Vec3[]{b.start(), b.elbow()},
               new Quat[]{b.upper(), b.lower()},
               new double[]{0.0, BentLimb.LEG[0]},
               new double[]{upper, b.end().subtract(b.elbow()).length() / 6.0}
            );
         }
      }

      private static Quat onto(Vec3 from, Vec3 to) {
         double c = from.dot(to);
         if (c < -0.999) {
            return Quat.IDENTITY;
         } else {
            Vec3 x = from.cross(to);
            return new Quat(x.x(), x.y(), x.z(), 1.0 + c);
         }
      }

      public Vec3 place(BentLimb.Vertex v, double x, double z) {
         double y = v.position().y();
         if (v.joint() < 0) {
            int p = v.piece();
            return this.origin[p].add(this.turn[p].rotate(new Vec3(x, (y - this.from[p]) * this.scale[p], z)));
         } else {
            int a = v.joint();
            int b = a + 1;
            Vec3 joint = this.origin[b];
            Vec3 down = this.turn[a].rotate(Vec3.Y);
            Vec3 next = this.turn[b].rotate(Vec3.Y);
            Vec3 plane = down.add(next);
            double size = plane.length();
            Vec3 first = this.turn[a].rotate(new Vec3(x, 0.0, z));
            Vec3 second = this.turn[b].rotate(new Vec3(x, 0.0, z));
            if (size > 0.001) {
               plane = plane.multiply(1.0 / size);
               double cos = plane.dot(down);
               double by = Math.max(cos, Math.sqrt(Math.max(0.0, 1.0 - cos * cos)));
               first = first.add(down.multiply(-first.dot(plane) / by));
               second = second.add(next.multiply(-second.dot(plane) / by));
            }

            return joint.add(first.add(second).multiply(0.5));
         }
      }

      public Vec3 normal(BentLimb.Vertex v) {
         return this.turn[v.piece()].rotate(v.normal());
      }
   }

   public record Vertex(Vec3 position, Vec3 normal, double u, double v, int piece, int joint) {
   }
}
