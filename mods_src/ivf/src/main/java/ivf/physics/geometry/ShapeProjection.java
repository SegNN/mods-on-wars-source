package ivf.physics.geometry;

import ivf.physics.body.BodyDefinition;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;

public final class ShapeProjection {
   private ShapeProjection() {
   }

   public static double support(ShapeSpec shape, Vec3 direction) {
      if (shape instanceof ShapeSpec.Box b) {
         return Math.abs(direction.x()) * b.halfExtents().x() + Math.abs(direction.y()) * b.halfExtents().y() + Math.abs(direction.z()) * b.halfExtents().z();
      } else if (shape instanceof ShapeSpec.Sphere s) {
         return s.radius() * direction.length();
      } else if (shape instanceof ShapeSpec.Cylinder c) {
         return c.radius() * Math.hypot(direction.x(), direction.z()) + c.halfHeight() * Math.abs(direction.y());
      } else if (shape instanceof ConvexPolyhedron p) {
         double[] range = p.dotRange(direction.x(), direction.y(), direction.z());
         return range[1];
      } else {
         throw new IllegalArgumentException("Unsupported shape");
      }
   }

   public static ShapeProjection.Range range(BodyDefinition definition, BodyState state, Vec3 worldAxis) {
      Vec3 axis = worldAxis.normalized();
      double min = Double.POSITIVE_INFINITY;
      double max = Double.NEGATIVE_INFINITY;

      for (ShapeChild child : definition.shapes()) {
         ShapeProjection.Range range = range(child, state, axis);
         max = Math.max(max, range.maximum());
         min = Math.min(min, range.minimum());
      }

      return new ShapeProjection.Range(min, max);
   }

   public static ShapeProjection.Range range(ShapeChild child, BodyState state, Vec3 worldAxis) {
      Vec3 axis = worldAxis.normalized();
      Vec3 local = state.rotation().multiply(child.rotation()).conjugate().rotate(axis);
      double origin = state.worldPoint(child.position()).dot(axis);
      if (child.shape() instanceof ConvexPolyhedron p) {
         double[] dots = p.dotRange(local.x(), local.y(), local.z());
         return new ShapeProjection.Range(origin + dots[0], origin + dots[1]);
      } else {
         return new ShapeProjection.Range(origin - support(child.shape(), local.multiply(-1.0)), origin + support(child.shape(), local));
      }
   }

   public record Range(double minimum, double maximum) {
   }
}
