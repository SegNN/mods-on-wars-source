package ivf.aircraft.frame;

import ivf.physics.geometry.ConvexPolyhedron;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;

public final class Hulls {
   public static final double TOLERANCE = 1.0E-7;

   private Hulls() {
   }

   public static ConvexPolyhedron convex(List<Vec3> cloud) {
      ArrayList<Vec3> points = new ArrayList<>();
      double size = 0.0;

      for (Vec3 p : cloud) {
         for (Vec3 q : cloud) {
            size = Math.max(size, p.subtract(q).length());
         }
      }

      if (!(size > 0.0)) {
         throw new IllegalArgumentException("Degenerate hull");
      } else {
         double eps = size * 1.0E-7;

         for (Vec3 p : cloud) {
            if (points.stream().noneMatch(q -> q.subtract(p).length() <= eps)) {
               points.add(p);
            }
         }

         if (points.size() < 4) {
            throw new IllegalArgumentException("Hull needs four points");
         } else {
            int a = 0;
            int b = 1;
            double best = -1.0;

            for (int i = 0; i < points.size(); i++) {
               for (int j = i + 1; j < points.size(); j++) {
                  double d = points.get(i).subtract(points.get(j)).length();
                  if (d > best) {
                     best = d;
                     a = i;
                     b = j;
                  }
               }
            }

            Vec3 pa = points.get(a);
            Vec3 line = points.get(b).subtract(pa).normalized();
            int c = -1;
            best = eps;

            for (int i = 0; i < points.size(); i++) {
               Vec3 r = points.get(i).subtract(pa);
               double d = r.subtract(line.multiply(r.dot(line))).length();
               if (d > best) {
                  best = d;
                  c = i;
               }
            }

            if (c < 0) {
               throw new IllegalArgumentException("Collinear hull");
            } else {
               Vec3 normal = points.get(b).subtract(pa).cross(points.get(c).subtract(pa)).normalized();
               int d = -1;
               best = eps;

               for (int ix = 0; ix < points.size(); ix++) {
                  double h = Math.abs(points.get(ix).subtract(pa).dot(normal));
                  if (h > best) {
                     best = h;
                     d = ix;
                  }
               }

               if (d < 0) {
                  throw new IllegalArgumentException("Flat hull");
               } else {
                  ArrayList<int[]> faces = new ArrayList<>();
                  Vec3 inside = pa.add(points.get(b)).add(points.get(c)).add(points.get(d)).multiply(0.25);

                  for (int[] f : new int[][]{{a, b, c}, {a, c, d}, {a, d, b}, {b, d, c}}) {
                     faces.add(outward(points, f, inside));
                  }

                  for (int px = 0; px < points.size(); px++) {
                     if (px != a && px != b && px != c && px != d) {
                        Vec3 point = points.get(px);
                        ArrayList<int[]> visible = new ArrayList<>();

                        for (int[] f : faces) {
                           if (distance(points, f, point) > eps) {
                              visible.add(f);
                           }
                        }

                        if (!visible.isEmpty()) {
                           HashSet<Long> edges = new HashSet<>();

                           for (int[] fx : visible) {
                              for (int k = 0; k < 3; k++) {
                                 edges.add(key(fx[k], fx[(k + 1) % 3]));
                              }
                           }

                           faces.removeAll(visible);

                           for (int[] fx : visible) {
                              for (int k = 0; k < 3; k++) {
                                 int u = fx[k];
                                 int v = fx[(k + 1) % 3];
                                 if (!edges.contains(key(v, u))) {
                                    faces.add(new int[]{u, v, px});
                                 }
                              }
                           }
                        }
                     }
                  }

                  LinkedHashMap<Integer, Integer> index = new LinkedHashMap<>();
                  ArrayList<Vec3> vertices = new ArrayList<>();
                  ArrayList<List<Integer>> out = new ArrayList<>();

                  for (int[] fx : faces) {
                     ArrayList<Integer> face = new ArrayList<>(3);

                     for (int v : fx) {
                        face.add(index.computeIfAbsent(v, kx -> {
                           vertices.add(points.get(kx));
                           return vertices.size() - 1;
                        }));
                     }

                     out.add(face);
                  }

                  return new ConvexPolyhedron(vertices, out);
               }
            }
         }
      }
   }

   private static int[] outward(List<Vec3> points, int[] f, Vec3 inside) {
      return distance(points, f, inside) > 0.0 ? new int[]{f[0], f[2], f[1]} : f;
   }

   private static double distance(List<Vec3> points, int[] f, Vec3 p) {
      Vec3 a = points.get(f[0]);
      Vec3 n = points.get(f[1]).subtract(a).cross(points.get(f[2]).subtract(a));
      return n.normalized().dot(p.subtract(a));
   }

   private static long key(int from, int to) {
      return (long)from << 32 | to & 4294967295L;
   }
}
