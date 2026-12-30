package ivf.physics.bridge;

import ivf.physics.geometry.ConvexPolyhedron;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

public final class CompoundRaycast {
   private final CompoundRaycast.Node root;
   private final List<ShapeChild> shapes;

   public CompoundRaycast(Collection<ShapeChild> shapes) {
      if (shapes.isEmpty()) {
         throw new IllegalArgumentException("Empty ray geometry");
      } else {
         this.shapes = List.copyOf(shapes);
         ArrayList<CompoundRaycast.Leaf> leaves = new ArrayList<>();
         HashSet<String> ids = new HashSet<>();

         for (ShapeChild child : this.shapes) {
            if (!ids.add(child.elementId())) {
               throw new IllegalArgumentException("Duplicate ray leaf");
            }

            CompoundRaycast.Plane[] planes = null;
            if (child.shape() instanceof ConvexPolyhedron poly) {
               planes = new CompoundRaycast.Plane[poly.faces().size()];
               int i = 0;

               for (List<Integer> face : poly.faces()) {
                  Vec3 a = poly.vertices().get(face.get(0));
                  Vec3 b = poly.vertices().get(face.get(1));
                  Vec3 c = poly.vertices().get(face.get(2));
                  Vec3 normal = b.subtract(a).cross(c.subtract(a)).normalized();
                  planes[i++] = new CompoundRaycast.Plane(normal, normal.dot(a));
               }
            }

            leaves.add(new CompoundRaycast.Leaf(child, child.rotation().conjugate(), planes, bounds(child)));
         }

         this.root = build(leaves);
      }
   }

   public List<ShapeChild> shapes() {
      return this.shapes;
   }

   public CompoundRaycast.Hit cast(Vec3 position, Quat rotation, Vec3 start, Vec3 end) {
      Quat inverse = rotation.conjugate();
      Vec3 a = inverse.rotate(start.subtract(position));
      Vec3 delta = inverse.rotate(end.subtract(start));
      if (delta.lengthSquared() < 1.0E-24) {
         return null;
      } else {
         CompoundRaycast.Search search = new CompoundRaycast.Search();
         visit(this.root, a, delta, search);
         return search.leaf == null ? null : new CompoundRaycast.Hit(search.leaf.child().elementId(), search.fraction);
      }
   }

   public List<CompoundRaycast.Interval> intervals(Vec3 position, Quat rotation, Vec3 start, Vec3 end) {
      Quat inverse = rotation.conjugate();
      Vec3 a = inverse.rotate(start.subtract(position));
      Vec3 d = inverse.rotate(end.subtract(start));
      if (d.lengthSquared() < 1.0E-24) {
         return List.of();
      } else {
         ArrayList<CompoundRaycast.Interval> result = new ArrayList<>();
         intervals(this.root, a, d, rotation, result);
         result.sort(Comparator.comparingDouble(CompoundRaycast.Interval::enter).thenComparing(CompoundRaycast.Interval::elementId));
         return List.copyOf(result);
      }
   }

   private static void intervals(CompoundRaycast.Node node, Vec3 a, Vec3 d, Quat rotation, List<CompoundRaycast.Interval> output) {
      if (boxFraction(node.bounds(), a, d, 1.0) != Double.POSITIVE_INFINITY) {
         if (node.leaves() == null) {
            intervals(node.left(), a, d, rotation, output);
            intervals(node.right(), a, d, rotation, output);
         } else {
            for (CompoundRaycast.Leaf leaf : node.leaves()) {
               Vec3 start = leaf.inverse().rotate(a.subtract(leaf.child().position()));
               Vec3 delta = leaf.inverse().rotate(d);
               double near = Double.NEGATIVE_INFINITY;
               double far = Double.POSITIVE_INFINITY;
               Vec3 n = delta.normalized().multiply(-1.0);
               ShapeSpec shape = leaf.child().shape();
               CompoundRaycast.Plane[] planes = leaf.planes();
               if (shape instanceof ShapeSpec.Box box) {
                  Vec3 h = box.halfExtents();
                  planes = new CompoundRaycast.Plane[]{
                     new CompoundRaycast.Plane(Vec3.X, h.x()),
                     new CompoundRaycast.Plane(Vec3.X.multiply(-1.0), h.x()),
                     new CompoundRaycast.Plane(Vec3.Y, h.y()),
                     new CompoundRaycast.Plane(Vec3.Y.multiply(-1.0), h.y()),
                     new CompoundRaycast.Plane(Vec3.Z, h.z()),
                     new CompoundRaycast.Plane(Vec3.Z.multiply(-1.0), h.z())
                  };
               }

               if (planes == null) {
                  if (shape instanceof ShapeSpec.Sphere sphere) {
                     double aa = delta.lengthSquared();
                     double b = start.dot(delta);
                     double disc = b * b - aa * (start.lengthSquared() - sphere.radius() * sphere.radius());
                     if (disc < 0.0) {
                        continue;
                     }

                     near = (-b - Math.sqrt(disc)) / aa;
                     far = (-b + Math.sqrt(disc)) / aa;
                     n = start.add(delta.multiply(near)).normalized();
                  } else if (shape instanceof ShapeSpec.Cylinder cylinder) {
                     double aa = delta.x() * delta.x() + delta.z() * delta.z();
                     double b = start.x() * delta.x() + start.z() * delta.z();
                     double c = start.x() * start.x() + start.z() * start.z() - cylinder.radius() * cylinder.radius();
                     if (aa < 1.0E-24) {
                        if (c > 0.0) {
                           continue;
                        }
                     } else {
                        double disc = b * b - aa * c;
                        if (disc < 0.0) {
                           continue;
                        }

                        near = (-b - Math.sqrt(disc)) / aa;
                        far = (-b + Math.sqrt(disc)) / aa;
                        Vec3 p = start.add(delta.multiply(near));
                        n = new Vec3(p.x(), 0.0, p.z()).normalized();
                     }

                     if (Math.abs(delta.y()) < 1.0E-14) {
                        if (Math.abs(start.y()) > cylinder.halfHeight()) {
                           continue;
                        }
                     } else {
                        double t1 = (-cylinder.halfHeight() - start.y()) / delta.y();
                        double t2 = (cylinder.halfHeight() - start.y()) / delta.y();
                        double cap = Math.min(t1, t2);
                        if (cap > near) {
                           near = cap;
                           n = Vec3.Y.multiply(delta.y() > 0.0 ? -1.0 : 1.0);
                        }

                        far = Math.min(far, Math.max(t1, t2));
                     }
                  }
               } else {
                  for (CompoundRaycast.Plane p : planes) {
                     double outside = p.normal().dot(start) - p.distance();
                     double speed = p.normal().dot(delta);
                     if (Math.abs(speed) < 1.0E-14) {
                        if (outside > 1.0E-10) {
                           far = Double.NEGATIVE_INFINITY;
                           break;
                        }
                     } else {
                        double t = -outside / speed;
                        if (speed < 0.0 && t > near) {
                           near = t;
                           n = p.normal();
                        } else if (speed > 0.0) {
                           far = Math.min(far, t);
                        }
                     }
                  }
               }

               if (!(far < 0.0) && !(near > 1.0) && !(near > far + 1.0E-12)) {
                  output.add(
                     new CompoundRaycast.Interval(
                        leaf.child().elementId(), Math.max(0.0, near), far, rotation.rotate(leaf.child().rotation().rotate(n)), near < -1.0E-8
                     )
                  );
               }
            }
         }
      }
   }

   private static void visit(CompoundRaycast.Node node, Vec3 start, Vec3 delta, CompoundRaycast.Search search) {
      if (boxFraction(node.bounds(), start, delta, search.fraction) != Double.POSITIVE_INFINITY) {
         if (node.leaves() != null) {
            for (CompoundRaycast.Leaf leaf : node.leaves()) {
               if (boxFraction(leaf.bounds(), start, delta, search.fraction) != Double.POSITIVE_INFINITY) {
                  Vec3 a = leaf.inverse().rotate(start.subtract(leaf.child().position()));
                  Vec3 d = leaf.inverse().rotate(delta);
                  double t = solidFraction(leaf, a, d, search.fraction);
                  if (t <= search.fraction && (search.leaf == null || t < search.fraction)) {
                     search.fraction = t;
                     search.leaf = leaf;
                  }
               }
            }
         } else {
            double left = boxFraction(node.left().bounds(), start, delta, search.fraction);
            double right = boxFraction(node.right().bounds(), start, delta, search.fraction);
            if (left <= right) {
               visit(node.left(), start, delta, search);
               visit(node.right(), start, delta, search);
            } else {
               visit(node.right(), start, delta, search);
               visit(node.left(), start, delta, search);
            }
         }
      }
   }

   private static CompoundRaycast.Node build(List<CompoundRaycast.Leaf> leaves) {
      CollisionBox box = leaves.get(0).bounds();

      for (int i = 1; i < leaves.size(); i++) {
         box = box.union(leaves.get(i).bounds());
      }

      if (leaves.size() <= 4) {
         return new CompoundRaycast.Node(box, null, null, List.copyOf(leaves));
      } else {
         Vec3 half = box.halfExtents();
         int axis = half.x() >= half.y() && half.x() >= half.z() ? 0 : (half.y() >= half.z() ? 1 : 2);
         leaves.sort(Comparator.comparingDouble(l -> component(l.bounds().center(), axis)));
         int middle = leaves.size() / 2;
         return new CompoundRaycast.Node(
            box, build(new ArrayList<>(leaves.subList(0, middle))), build(new ArrayList<>(leaves.subList(middle, leaves.size()))), null
         );
      }
   }

   private static double component(Vec3 p, int axis) {
      return axis == 0 ? p.x() : (axis == 1 ? p.y() : p.z());
   }

   private static double boxFraction(CollisionBox box, Vec3 a, Vec3 d, double limit) {
      double near = 0.0;
      double far = limit;

      for (int axis = 0; axis < 3; axis++) {
         double start = component(a, axis);
         double delta = component(d, axis);
         double min = component(box.minimum(), axis);
         double max = component(box.maximum(), axis);
         if (Math.abs(delta) < 1.0E-14) {
            if (start < min || start > max) {
               return Double.POSITIVE_INFINITY;
            }
         } else {
            double t1 = (min - start) / delta;
            double t2 = (max - start) / delta;
            near = Math.max(near, Math.min(t1, t2));
            far = Math.min(far, Math.max(t1, t2));
            if (near > far) {
               return Double.POSITIVE_INFINITY;
            }
         }
      }

      return near;
   }

   private static double solidFraction(CompoundRaycast.Leaf leaf, Vec3 a, Vec3 d, double limit) {
      ShapeSpec shape = leaf.child().shape();
      if (shape instanceof ShapeSpec.Box box) {
         return boxFraction(CollisionBox.centered(Vec3.ZERO, box.halfExtents()), a, d, limit);
      } else if (shape instanceof ShapeSpec.Sphere sphere) {
         return sphereFraction(a, d, sphere.radius(), limit);
      } else if (shape instanceof ShapeSpec.Cylinder cylinder) {
         return cylinderFraction(a, d, cylinder, limit);
      } else {
         double near = 0.0;
         double far = limit;

         for (CompoundRaycast.Plane plane : leaf.planes()) {
            double outside = plane.normal().dot(a) - plane.distance();
            double speed = plane.normal().dot(d);
            if (Math.abs(speed) < 1.0E-14) {
               if (outside > 1.0E-10) {
                  return Double.POSITIVE_INFINITY;
               }
            } else {
               double t = -outside / speed;
               if (speed < 0.0) {
                  near = Math.max(near, t);
               } else {
                  far = Math.min(far, t);
               }

               if (near > far + 1.0E-12) {
                  return Double.POSITIVE_INFINITY;
               }
            }
         }

         return near <= limit ? near : Double.POSITIVE_INFINITY;
      }
   }

   private static double sphereFraction(Vec3 a, Vec3 d, double radius, double limit) {
      double c = a.lengthSquared() - radius * radius;
      if (c <= 0.0) {
         return 0.0;
      } else {
         double qa = d.lengthSquared();
         double qb = a.dot(d);
         double disc = qb * qb - qa * c;
         if (disc < 0.0) {
            return Double.POSITIVE_INFINITY;
         } else {
            double t = (-qb - Math.sqrt(disc)) / qa;
            return t >= 0.0 && t <= limit ? t : Double.POSITIVE_INFINITY;
         }
      }
   }

   private static double cylinderFraction(Vec3 a, Vec3 d, ShapeSpec.Cylinder cylinder, double limit) {
      double near = 0.0;
      double far = limit;
      if (Math.abs(d.y()) < 1.0E-14) {
         if (Math.abs(a.y()) > cylinder.halfHeight()) {
            return Double.POSITIVE_INFINITY;
         }
      } else {
         double t1 = (-cylinder.halfHeight() - a.y()) / d.y();
         double t2 = (cylinder.halfHeight() - a.y()) / d.y();
         near = Math.max(near, Math.min(t1, t2));
         far = Math.min(limit, Math.max(t1, t2));
      }

      double qa = d.x() * d.x() + d.z() * d.z();
      double qb = a.x() * d.x() + a.z() * d.z();
      double qc = a.x() * a.x() + a.z() * a.z() - cylinder.radius() * cylinder.radius();
      if (qa < 1.0E-24) {
         if (qc > 0.0) {
            return Double.POSITIVE_INFINITY;
         }
      } else {
         double disc = qb * qb - qa * qc;
         if (disc < 0.0) {
            return Double.POSITIVE_INFINITY;
         }

         double sqrt = Math.sqrt(disc);
         near = Math.max(near, (-qb - sqrt) / qa);
         far = Math.min(far, (-qb + sqrt) / qa);
      }

      return near <= far && near <= limit ? near : Double.POSITIVE_INFINITY;
   }

   private static CollisionBox bounds(ShapeChild child) {
      List<Vec3> points;
      if (child.shape() instanceof ConvexPolyhedron poly) {
         points = poly.vertices();
      } else {
         Vec3 half = child.shape() instanceof ShapeSpec.Box box
            ? box.halfExtents()
            : (
               child.shape() instanceof ShapeSpec.Sphere sphere
                  ? new Vec3(sphere.radius(), sphere.radius(), sphere.radius())
                  : new Vec3(
                     ((ShapeSpec.Cylinder)child.shape()).radius(),
                     ((ShapeSpec.Cylinder)child.shape()).halfHeight(),
                     ((ShapeSpec.Cylinder)child.shape()).radius()
                  )
            );
         ArrayList<Vec3> corners = new ArrayList<>();

         for (int x : new int[]{-1, 1}) {
            for (int y : new int[]{-1, 1}) {
               for (int z : new int[]{-1, 1}) {
                  corners.add(new Vec3(x * half.x(), y * half.y(), z * half.z()));
               }
            }
         }

         points = corners;
      }

      Vec3 first = child.position().add(child.rotation().rotate(points.get(0)));
      Vec3 min = first;
      Vec3 max = first;

      for (Vec3 p : points) {
         Vec3 v = child.position().add(child.rotation().rotate(p));
         min = new Vec3(Math.min(min.x(), v.x()), Math.min(min.y(), v.y()), Math.min(min.z(), v.z()));
         max = new Vec3(Math.max(max.x(), v.x()), Math.max(max.y(), v.y()), Math.max(max.z(), v.z()));
      }

      Vec3 epsilon = new Vec3(1.0E-9, 1.0E-9, 1.0E-9);
      return new CollisionBox(min.subtract(epsilon), max.add(epsilon));
   }

   public record Hit(String elementId, double fraction) {
   }

   public record Interval(String elementId, double enter, double exit, Vec3 normal, boolean startedInside) {
   }

   private record Leaf(ShapeChild child, Quat inverse, CompoundRaycast.Plane[] planes, CollisionBox bounds) {
   }

   private record Node(CollisionBox bounds, CompoundRaycast.Node left, CompoundRaycast.Node right, List<CompoundRaycast.Leaf> leaves) {
   }

   private record Plane(Vec3 normal, double distance) {
   }

   private static final class Search {
      private CompoundRaycast.Leaf leaf;
      private double fraction = 1.0;
   }
}
