package ivf.physics.bridge;

import ivf.physics.body.BodyDefinition;
import ivf.physics.body.BodyState;
import ivf.physics.geometry.ShapeProjection;
import ivf.physics.math.Vec3;

public record CollisionBox(Vec3 minimum, Vec3 maximum) {
   public CollisionBox(Vec3 minimum, Vec3 maximum) {
      if (!(minimum.x() >= maximum.x()) && !(minimum.y() >= maximum.y()) && !(minimum.z() >= maximum.z())) {
         this.minimum = minimum;
         this.maximum = maximum;
      } else {
         throw new IllegalArgumentException("Empty collision box");
      }
   }

   public static CollisionBox centered(Vec3 center, Vec3 half) {
      return new CollisionBox(center.subtract(half), center.add(half));
   }

   public Vec3 center() {
      return this.minimum.add(this.maximum).multiply(0.5);
   }

   public Vec3 halfExtents() {
      return this.maximum.subtract(this.minimum).multiply(0.5);
   }

   public Vec3 feet() {
      return new Vec3(this.center().x(), this.minimum.y(), this.center().z());
   }

   public CollisionBox moved(Vec3 delta) {
      return new CollisionBox(this.minimum.add(delta), this.maximum.add(delta));
   }

   public CollisionBox expanded(double margin) {
      if (Double.isFinite(margin) && !(margin < 0.0)) {
         Vec3 delta = new Vec3(margin, margin, margin);
         return new CollisionBox(this.minimum.subtract(delta), this.maximum.add(delta));
      } else {
         throw new IllegalArgumentException("Margin");
      }
   }

   public CollisionBox union(CollisionBox other) {
      return new CollisionBox(
         new Vec3(Math.min(this.minimum.x(), other.minimum.x()), Math.min(this.minimum.y(), other.minimum.y()), Math.min(this.minimum.z(), other.minimum.z())),
         new Vec3(Math.max(this.maximum.x(), other.maximum.x()), Math.max(this.maximum.y(), other.maximum.y()), Math.max(this.maximum.z(), other.maximum.z()))
      );
   }

   public static CollisionBox of(BodyDefinition definition, BodyState state) {
      ShapeProjection.Range x = ShapeProjection.range(definition, state, Vec3.X);
      ShapeProjection.Range y = ShapeProjection.range(definition, state, Vec3.Y);
      ShapeProjection.Range z = ShapeProjection.range(definition, state, Vec3.Z);
      return new CollisionBox(new Vec3(x.minimum(), y.minimum(), z.minimum()), new Vec3(x.maximum(), y.maximum(), z.maximum()));
   }

   public static CollisionBox sweepEnvelope(BodyDefinition definition, BodyState state, double seconds, double maximumAcceleration) {
      return sweepEnvelope(state, definition.radiusBound(), seconds, maximumAcceleration);
   }

   public static CollisionBox sweepEnvelope(BodyState state, double geometryRadius, double seconds, double maximumAcceleration) {
      if (!Double.isFinite(seconds) || seconds < 0.0 || !Double.isFinite(maximumAcceleration) || maximumAcceleration < 0.0) {
         throw new IllegalArgumentException("Sweep preparation budget");
      } else if (Double.isFinite(geometryRadius) && !(geometryRadius <= 0.0)) {
         double radius = geometryRadius + 0.5 * maximumAcceleration * seconds * seconds;
         Vec3 half = new Vec3(radius, radius, radius);
         return centered(state.centerOfMass(), half).union(centered(state.centerOfMass().add(state.linearVelocity().multiply(seconds)), half));
      } else {
         throw new IllegalArgumentException("Geometry radius");
      }
   }
}
