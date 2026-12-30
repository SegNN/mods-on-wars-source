package ivf.physics.geometry;

import ivf.physics.math.Vec3;

public sealed interface ShapeSpec permits ShapeSpec.Box, ShapeSpec.Sphere, ShapeSpec.Cylinder, ConvexPolyhedron {
   double radiusBound();

   double radiusAbout(Vec3 var1);

   double smallestFeature();

   public record Box(Vec3 halfExtents) implements ShapeSpec {
      public Box(Vec3 halfExtents) {
         if (!(halfExtents.x() <= 0.0) && !(halfExtents.y() <= 0.0) && !(halfExtents.z() <= 0.0)) {
            this.halfExtents = halfExtents;
         } else {
            throw new IllegalArgumentException("Box size");
         }
      }

      @Override
      public double radiusBound() {
         return this.halfExtents.length();
      }

      @Override
      public double radiusAbout(Vec3 localPoint) {
         double x = Math.abs(localPoint.x()) + this.halfExtents.x();
         double y = Math.abs(localPoint.y()) + this.halfExtents.y();
         double z = Math.abs(localPoint.z()) + this.halfExtents.z();
         return Math.sqrt(x * x + y * y + z * z);
      }

      @Override
      public double smallestFeature() {
         return 2.0 * Math.min(this.halfExtents.x(), Math.min(this.halfExtents.y(), this.halfExtents.z()));
      }
   }

   public record Cylinder(double radius, double halfHeight, double contactRadius) implements ShapeSpec {
      public Cylinder(double radius, double halfHeight) {
         this(radius, halfHeight, 0.0);
      }

      public Cylinder(double radius, double halfHeight, double contactRadius) {
         if (Double.isFinite(radius)
            && Double.isFinite(halfHeight)
            && !(radius <= 0.0)
            && !(halfHeight <= 0.0)
            && Double.isFinite(contactRadius)
            && !(contactRadius < 0.0)
            && !(contactRadius >= Math.min(radius, halfHeight))) {
            this.radius = radius;
            this.halfHeight = halfHeight;
            this.contactRadius = contactRadius;
         } else {
            throw new IllegalArgumentException("Cylinder size");
         }
      }

      @Override
      public double radiusBound() {
         return Math.hypot(this.radius, this.halfHeight);
      }

      @Override
      public double radiusAbout(Vec3 localPoint) {
         double radial = Math.hypot(localPoint.x(), localPoint.z()) + this.radius;
         double axial = Math.abs(localPoint.y()) + this.halfHeight;
         return Math.hypot(radial, axial);
      }

      @Override
      public double smallestFeature() {
         return 2.0 * Math.min(this.radius, this.halfHeight);
      }
   }

   public record Sphere(double radius) implements ShapeSpec {
      public Sphere(double radius) {
         if (Double.isFinite(radius) && !(radius <= 0.0)) {
            this.radius = radius;
         } else {
            throw new IllegalArgumentException("Sphere radius");
         }
      }

      @Override
      public double radiusBound() {
         return this.radius;
      }

      @Override
      public double radiusAbout(Vec3 localPoint) {
         return localPoint.length() + this.radius;
      }

      @Override
      public double smallestFeature() {
         return 2.0 * this.radius;
      }
   }
}
