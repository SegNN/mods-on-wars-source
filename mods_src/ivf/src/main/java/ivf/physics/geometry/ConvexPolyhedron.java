package ivf.physics.geometry;

import ivf.physics.math.Mat3;
import ivf.physics.math.Vec3;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ConvexPolyhedron implements ShapeSpec {
   private final List<Vec3> vertices;
   private final List<List<Integer>> faces;
   private final double volume;
   private final double radius;
   private final double feature;
   private final Vec3 center;
   private final Mat3 densityOneInertia;
   private final double[] coordinates;

   public ConvexPolyhedron(List<Vec3> vertices, List<List<Integer>> faces) {
      this.vertices = List.copyOf(vertices);
      this.coordinates = new double[3 * this.vertices.size()];

      for (int i = 0; i < this.vertices.size(); i++) {
         Vec3 v = this.vertices.get(i);
         this.coordinates[3 * i] = v.x();
         this.coordinates[3 * i + 1] = v.y();
         this.coordinates[3 * i + 2] = v.z();
      }

      this.faces = faces.stream().map(List::copyOf).toList();
      if (vertices.size() >= 4 && vertices.size() <= 128 && faces.size() >= 4 && faces.size() <= 256) {
         Vec3 reference = Vec3.ZERO;

         for (Vec3 v : this.vertices) {
            reference = reference.add(v.multiply(1.0 / vertices.size()));
         }

         double scale = 0.0;

         for (Vec3 v : this.vertices) {
            scale = Math.max(scale, v.subtract(reference).length());
         }

         if (scale <= 0.0) {
            throw new IllegalArgumentException("Degenerate solid");
         } else {
            double epsilon = scale * 1.0E-9;

            for (int i = 0; i < vertices.size(); i++) {
               for (int j = 0; j < i; j++) {
                  if (vertices.get(i).subtract(vertices.get(j)).length() < epsilon) {
                     throw new IllegalArgumentException("Repeated vertex");
                  }
               }
            }

            Set<Long> edges = new HashSet<>();
            Set<Integer> used = new HashSet<>();
            double minRadius = Double.POSITIVE_INFINITY;
            double total = 0.0;
            Vec3 first = Vec3.ZERO;
            Mat3 second = Mat3.ZERO;

            for (List<Integer> face : this.faces) {
               if (face.size() < 3 || new HashSet<>(face).size() != face.size()) {
                  throw new IllegalArgumentException("Invalid face");
               }

               for (int index : face) {
                  if (index < 0 || index >= vertices.size()) {
                     throw new IllegalArgumentException("Face vertex index");
                  }

                  used.add(index);
               }

               Vec3 a = vertices.get(face.get(0));
               Vec3 b = vertices.get(face.get(1));
               Vec3 c = vertices.get(face.get(2));
               Vec3 cross = b.subtract(a).cross(c.subtract(a));
               if (cross.length() < epsilon * scale) {
                  throw new IllegalArgumentException("Degenerate face");
               }

               Vec3 normal = cross.normalized();
               double distance = normal.dot(a.subtract(reference));
               if (distance <= epsilon) {
                  throw new IllegalArgumentException("Face must point outwards from a solid volume");
               }

               minRadius = Math.min(minRadius, distance);

               for (Vec3 v : this.vertices) {
                  if (normal.dot(v.subtract(a)) > epsilon) {
                     throw new IllegalArgumentException("Non-convex geometry: split the part into convex solids");
                  }
               }

               for (int i : face) {
                  if (Math.abs(normal.dot(vertices.get(i).subtract(a))) > epsilon) {
                     throw new IllegalArgumentException("Non-planar face");
                  }
               }

               for (int ix = 0; ix < face.size(); ix++) {
                  int from = face.get(ix);
                  int to = face.get((ix + 1) % face.size());
                  if (!edges.add(edge(from, to))) {
                     throw new IllegalArgumentException("Duplicate face edge");
                  }

                  Vec3 start = vertices.get(from);
                  Vec3 delta = vertices.get(to).subtract(start);

                  for (int index : face) {
                     if (delta.cross(vertices.get(index).subtract(start)).dot(normal) < -epsilon * delta.length()) {
                        throw new IllegalArgumentException("Face polygon must be simple and convex");
                     }
                  }
               }

               Vec3 ta = a.subtract(reference);

               for (int ix = 1; ix + 1 < face.size(); ix++) {
                  Vec3 tb = vertices.get(face.get(ix)).subtract(reference);
                  Vec3 tc = vertices.get(face.get(ix + 1)).subtract(reference);
                  double tetra = ta.dot(tb.cross(tc)) / 6.0;
                  if (tetra <= 0.0) {
                     throw new IllegalArgumentException("Invalid face triangulation");
                  }

                  Vec3 sum = ta.add(tb).add(tc);
                  total += tetra;
                  first = first.add(sum.multiply(tetra / 4.0));
                  Mat3 moment = Mat3.outer(sum, sum).add(Mat3.outer(ta, ta)).add(Mat3.outer(tb, tb)).add(Mat3.outer(tc, tc));
                  second = second.add(moment.multiply(tetra / 20.0));
               }
            }

            for (long edge : edges) {
               if (!edges.contains(edge((int)edge, (int)(edge >>> 32)))) {
                  throw new IllegalArgumentException("Open solid boundary");
               }
            }

            if (used.size() != vertices.size() || vertices.size() - edges.size() / 2 + faces.size() != 2) {
               throw new IllegalArgumentException("Invalid solid topology");
            } else if (Double.isFinite(total) && !(total <= 0.0)) {
               this.volume = total;
               Vec3 localCenter = first.multiply(1.0 / this.volume);
               this.center = reference.add(localCenter);
               Mat3 central = second.add(Mat3.outer(localCenter, localCenter).multiply(-this.volume));
               this.densityOneInertia = Mat3.diagonal(central.trace(), central.trace(), central.trace()).add(central.multiply(-1.0));
               this.densityOneInertia.requireInertia();
               this.radius = this.vertices.stream().mapToDouble(Vec3::length).max().orElseThrow();
               this.feature = 2.0 * minRadius;
            } else {
               throw new IllegalArgumentException("Invalid volume");
            }
         }
      } else {
         throw new IllegalArgumentException("Convex geometry budget: 4..128 vertices, 4..256 faces");
      }
   }

   private static long edge(int from, int to) {
      return (long)from << 32 | to & 4294967295L;
   }

   public List<Vec3> vertices() {
      return this.vertices;
   }

   public double[] dotRange(double dx, double dy, double dz) {
      double[] c = this.coordinates;
      double min = Double.POSITIVE_INFINITY;
      double max = Double.NEGATIVE_INFINITY;

      for (int i = 0; i < c.length; i += 3) {
         double d = c[i] * dx + c[i + 1] * dy + c[i + 2] * dz;
         if (d < min) {
            min = d;
         }

         if (d > max) {
            max = d;
         }
      }

      return new double[]{min, max};
   }

   public List<List<Integer>> faces() {
      return this.faces;
   }

   public double volume() {
      return this.volume;
   }

   public Vec3 center() {
      return this.center;
   }

   public Mat3 densityOneInertia() {
      return this.densityOneInertia;
   }

   @Override
   public double radiusBound() {
      return this.radius;
   }

   @Override
   public double radiusAbout(Vec3 localPoint) {
      double max = 0.0;

      for (Vec3 vertex : this.vertices) {
         max = Math.max(max, vertex.subtract(localPoint).length());
      }

      return max;
   }

   @Override
   public double smallestFeature() {
      return this.feature;
   }
}
