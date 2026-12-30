package ivf.physics.geometry;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

public final class CuboidCoalescer {
   private CuboidCoalescer() {
   }

   public static List<CuboidCoalescer.Leaf> compile(List<ShapeChild> shapes) {
      return compile(shapes, false);
   }

   public static List<CuboidCoalescer.Leaf> compile(List<ShapeChild> shapes, boolean removeCovered) {
      ArrayList<CuboidCoalescer.Leaf> leaves = new ArrayList<>();

      for (ShapeChild shape : shapes) {
         ShapeChild box = box(shape);
         leaves.add(new CuboidCoalescer.Leaf(box == null ? shape : box, List.of(shape)));
      }

      boolean changed;
      label42:
      do {
         changed = false;

         for (int i = 0; i < leaves.size(); i++) {
            for (int j = i + 1; j < leaves.size(); j++) {
               CuboidCoalescer.Leaf a = leaves.get(i);
               CuboidCoalescer.Leaf b = leaves.get(j);
               ShapeChild union = union(a.shape(), b.shape());
               if (union != null) {
                  ArrayList<ShapeChild> sources = new ArrayList<>(a.sources());
                  sources.addAll(b.sources());
                  leaves.set(i, new CuboidCoalescer.Leaf(union, sources));
                  leaves.remove(j);
                  changed = true;
                  continue label42;
               }
            }
         }
      } while (changed);

      if (removeCovered) {
         removeCovered(leaves);
      }

      return List.copyOf(leaves);
   }

   private static CuboidCoalescer.Bounds bounds(ShapeChild shape) {
      return shape.rotation().equals(Quat.IDENTITY) && shape.shape() instanceof ShapeSpec.Box box
         ? new CuboidCoalescer.Bounds(shape.position().subtract(box.halfExtents()), shape.position().add(box.halfExtents()))
         : null;
   }

   private static CuboidCoalescer.Bounds intersection(CuboidCoalescer.Bounds a, CuboidCoalescer.Bounds b) {
      Vec3 lo = new Vec3(Math.max(a.low().x(), b.low().x()), Math.max(a.low().y(), b.low().y()), Math.max(a.low().z(), b.low().z()));
      Vec3 hi = new Vec3(Math.min(a.high().x(), b.high().x()), Math.min(a.high().y(), b.high().y()), Math.min(a.high().z(), b.high().z()));
      return lo.x() < hi.x() && lo.y() < hi.y() && lo.z() < hi.z() ? new CuboidCoalescer.Bounds(lo, hi) : null;
   }

   private static void piece(List<CuboidCoalescer.Bounds> out, double x0, double y0, double z0, double x1, double y1, double z1) {
      if (x0 < x1 && y0 < y1 && z0 < z1) {
         out.add(new CuboidCoalescer.Bounds(new Vec3(x0, y0, z0), new Vec3(x1, y1, z1)));
      }
   }

   private static void subtract(CuboidCoalescer.Bounds a, CuboidCoalescer.Bounds cover, List<CuboidCoalescer.Bounds> out) {
      CuboidCoalescer.Bounds i = intersection(a, cover);
      if (i == null) {
         out.add(a);
      } else {
         Vec3 l = a.low();
         Vec3 h = a.high();
         Vec3 il = i.low();
         Vec3 ih = i.high();
         piece(out, l.x(), l.y(), l.z(), il.x(), h.y(), h.z());
         piece(out, ih.x(), l.y(), l.z(), h.x(), h.y(), h.z());
         piece(out, il.x(), l.y(), l.z(), ih.x(), il.y(), h.z());
         piece(out, il.x(), ih.y(), l.z(), ih.x(), h.y(), h.z());
         piece(out, il.x(), il.y(), l.z(), ih.x(), ih.y(), il.z());
         piece(out, il.x(), il.y(), ih.z(), ih.x(), ih.y(), h.z());
      }
   }

   private static void removeCovered(List<CuboidCoalescer.Leaf> leaves) {
      for (int index = 0; index < leaves.size(); index++) {
         CuboidCoalescer.Bounds target = bounds(leaves.get(index).shape());
         if (target != null) {
            List<CuboidCoalescer.Bounds> remainder = List.of(target);
            boolean bounded = true;

            for (int other = 0; other < leaves.size() && !remainder.isEmpty(); other++) {
               if (other != index) {
                  CuboidCoalescer.Bounds cover = bounds(leaves.get(other).shape());
                  if (cover != null && intersection(target, cover) != null) {
                     ArrayList<CuboidCoalescer.Bounds> next = new ArrayList<>();

                     for (CuboidCoalescer.Bounds fragment : remainder) {
                        subtract(fragment, cover, next);
                        if (next.size() > 4096) {
                           bounded = false;
                           break;
                        }
                     }

                     if (!bounded) {
                        break;
                     }

                     remainder = next;
                  }
               }
            }

            if (bounded && remainder.isEmpty()) {
               CuboidCoalescer.Leaf removed = leaves.get(index);

               for (int otherx = 0; otherx < leaves.size(); otherx++) {
                  if (otherx != index) {
                     CuboidCoalescer.Leaf kept = leaves.get(otherx);
                     CuboidCoalescer.Bounds cover = bounds(kept.shape());
                     if (cover != null && intersection(target, cover) != null) {
                        LinkedHashMap<String, ShapeChild> sources = new LinkedHashMap<>();

                        for (ShapeChild s : kept.sources()) {
                           sources.put(s.elementId(), s);
                        }

                        for (ShapeChild s : removed.sources()) {
                           sources.putIfAbsent(s.elementId(), s);
                        }

                        leaves.set(otherx, new CuboidCoalescer.Leaf(kept.shape(), List.copyOf(sources.values())));
                     }
                  }
               }

               leaves.remove(index--);
            }
         }
      }
   }

   public static ShapeChild box(ShapeChild s) {
      if (!s.rotation().equals(Quat.IDENTITY)) {
         return null;
      } else if (s.shape() instanceof ShapeSpec.Box) {
         return s;
      } else if (s.shape() instanceof ConvexPolyhedron p && p.vertices().size() == 8) {
         double[] lo = new double[]{Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY};
         double[] hi = new double[]{Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};

         for (Vec3 v : p.vertices()) {
            double[] a = new double[]{v.x(), v.y(), v.z()};

            for (int k = 0; k < 3; k++) {
               lo[k] = Math.min(lo[k], a[k]);
               hi[k] = Math.max(hi[k], a[k]);
            }
         }

         int corners = 0;

         for (Vec3 v : p.vertices()) {
            double[] a = new double[]{v.x(), v.y(), v.z()};
            int bit = 0;

            for (int k = 0; k < 3; k++) {
               if (a[k] != lo[k] && a[k] != hi[k]) {
                  return null;
               }

               if (a[k] == hi[k]) {
                  bit |= 1 << k;
               }
            }

            if ((corners & 1 << bit) != 0) {
               return null;
            }

            corners |= 1 << bit;
         }

         if (corners != 255) {
            return null;
         } else {
            Vec3 center = new Vec3((lo[0] + hi[0]) / 2.0, (lo[1] + hi[1]) / 2.0, (lo[2] + hi[2]) / 2.0);
            Vec3 half = new Vec3((hi[0] - lo[0]) / 2.0, (hi[1] - lo[1]) / 2.0, (hi[2] - lo[2]) / 2.0);
            return new ShapeChild(s.elementId(), s.position().add(center), Quat.IDENTITY, new ShapeSpec.Box(half));
         }
      } else {
         return null;
      }
   }

   private static ShapeChild union(ShapeChild a, ShapeChild b) {
      if (a.rotation().equals(Quat.IDENTITY)
         && b.rotation().equals(Quat.IDENTITY)
         && a.shape() instanceof ShapeSpec.Box aa
         && b.shape() instanceof ShapeSpec.Box bb) {
         Vec3 var16 = a.position().subtract(aa.halfExtents());
         Vec3 amax = a.position().add(aa.halfExtents());
         Vec3 bmin = b.position().subtract(bb.halfExtents());
         Vec3 bmax = b.position().add(bb.halfExtents());
         double[] al = new double[]{var16.x(), var16.y(), var16.z()};
         double[] ah = new double[]{amax.x(), amax.y(), amax.z()};
         double[] bl = new double[]{bmin.x(), bmin.y(), bmin.z()};
         double[] bh = new double[]{bmax.x(), bmax.y(), bmax.z()};

         for (int axis = 0; axis < 3; axis++) {
            boolean same = true;

            for (int k = 0; k < 3; k++) {
               if (k != axis && (al[k] != bl[k] || ah[k] != bh[k])) {
                  same = false;
               }
            }

            if (same && !(al[axis] > bh[axis]) && !(bl[axis] > ah[axis])) {
               al[axis] = Math.min(al[axis], bl[axis]);
               ah[axis] = Math.max(ah[axis], bh[axis]);
               return new ShapeChild(
                  a.elementId(),
                  new Vec3((al[0] + ah[0]) / 2.0, (al[1] + ah[1]) / 2.0, (al[2] + ah[2]) / 2.0),
                  Quat.IDENTITY,
                  new ShapeSpec.Box(new Vec3((ah[0] - al[0]) / 2.0, (ah[1] - al[1]) / 2.0, (ah[2] - al[2]) / 2.0))
               );
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private record Bounds(Vec3 low, Vec3 high) {
   }

   public record Leaf(ShapeChild shape, List<ShapeChild> sources) {
      public Leaf(ShapeChild shape, List<ShapeChild> sources) {
         sources = List.copyOf(sources);
         this.shape = shape;
         this.sources = sources;
      }
   }
}
