package ivf.physics.mass;

import ivf.physics.geometry.ConvexPolyhedron;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Mat3;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.Objects;

public record MassElement(String id, double mass, Vec3 center, Quat orientation, Mat3 inertia) {
   public MassElement(String id, double mass, Vec3 center, Quat orientation, Mat3 inertia) {
      if (id != null && !id.isBlank() && Double.isFinite(mass) && !(mass <= 0.0)) {
         Objects.requireNonNull(center);
         Objects.requireNonNull(orientation);
         Objects.requireNonNull(inertia).requireInertia();
         this.id = id;
         this.mass = mass;
         this.center = center;
         this.orientation = orientation;
         this.inertia = inertia;
      } else {
         throw new IllegalArgumentException("Invalid mass element");
      }
   }

   public static MassElement box(String id, double mass, Vec3 center, Quat rotation, Vec3 fullSize) {
      if (!(fullSize.x() <= 0.0) && !(fullSize.y() <= 0.0) && !(fullSize.z() <= 0.0)) {
         double x = fullSize.x();
         double y = fullSize.y();
         double z = fullSize.z();
         return new MassElement(
            id, mass, center, rotation, Mat3.diagonal(mass * (y * y + z * z) / 12.0, mass * (x * x + z * z) / 12.0, mass * (x * x + y * y) / 12.0)
         );
      } else {
         throw new IllegalArgumentException("Invalid box size");
      }
   }

   public static MassElement cylinder(String id, double mass, Vec3 center, Quat rotation, double radius, double height) {
      if (Double.isFinite(radius) && Double.isFinite(height) && !(radius <= 0.0) && !(height <= 0.0)) {
         double transverse = mass * (3.0 * radius * radius + height * height) / 12.0;
         return new MassElement(id, mass, center, rotation, Mat3.diagonal(transverse, mass * radius * radius / 2.0, transverse));
      } else {
         throw new IllegalArgumentException("Invalid cylinder");
      }
   }

   public static MassElement solid(String id, double mass, Vec3 origin, Quat rotation, ShapeSpec shape) {
      if (shape instanceof ShapeSpec.Box b) {
         return box(id, mass, origin, rotation, b.halfExtents().multiply(2.0));
      } else if (shape instanceof ShapeSpec.Cylinder c) {
         return cylinder(id, mass, origin, rotation, c.radius(), 2.0 * c.halfHeight());
      } else if (shape instanceof ShapeSpec.Sphere s) {
         double inertia = 0.4 * mass * s.radius() * s.radius();
         return new MassElement(id, mass, origin, rotation, Mat3.diagonal(inertia, inertia, inertia));
      } else if (shape instanceof ConvexPolyhedron p) {
         return new MassElement(id, mass, origin.add(rotation.rotate(p.center())), rotation, p.densityOneInertia().multiply(mass / p.volume()));
      } else {
         throw new IllegalArgumentException("Unsupported solid");
      }
   }
}
