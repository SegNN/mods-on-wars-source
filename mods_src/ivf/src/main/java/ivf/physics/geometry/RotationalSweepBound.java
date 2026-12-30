package ivf.physics.geometry;

import ivf.physics.body.BodyDefinition;
import ivf.physics.math.Vec3;

public record RotationalSweepBound(Vec3 axis, double radialOffset, double radius) {
   public static RotationalSweepBound of(BodyDefinition definition) {
      if (!definition.dynamic()) {
         throw new IllegalArgumentException("Dynamic sweep definition required");
      } else {
         Vec3 center = definition.mass().center();
         Vec3 axis = null;
         double offset = 0.0;
         double radius = definition.radiusBound();

         for (ShapeChild child : definition.shapes()) {
            if (!(child.shape() instanceof ShapeSpec.Cylinder)) {
               return new RotationalSweepBound(null, 0.0, radius);
            }

            Vec3 childAxis = child.rotation().rotate(Vec3.Y);
            if (axis == null) {
               axis = childAxis;
            } else if (axis.cross(childAxis).length() > 1.0E-10) {
               return new RotationalSweepBound(null, 0.0, radius);
            }

            Vec3 displacement = child.position().subtract(center);
            offset = Math.max(offset, axis.cross(displacement).length() + axis.cross(childAxis).length() * child.shape().radiusBound());
            radius = Math.max(radius, displacement.length() + child.shape().radiusBound());
         }

         return new RotationalSweepBound(axis, offset, radius);
      }
   }

   public double speed(Vec3 angularVelocity) {
      if (this.axis == null) {
         return angularVelocity.length() * this.radius;
      } else {
         double axial = angularVelocity.dot(this.axis);
         double tilt = angularVelocity.subtract(this.axis.multiply(axial)).length();
         return tilt * this.radius + Math.abs(axial) * this.radialOffset;
      }
   }
}
