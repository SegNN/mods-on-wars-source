package ivf.physics.body;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;

public record BodyState(Vec3 position, Quat rotation, Vec3 centerOfMass, Vec3 linearVelocity, Vec3 angularVelocity, boolean active) {
   public Vec3 worldPoint(Vec3 localPoint) {
      return this.position.add(this.rotation.rotate(localPoint));
   }

   public Vec3 pointVelocity(Vec3 point) {
      return this.linearVelocity.add(this.angularVelocity.cross(point.subtract(this.centerOfMass)));
   }
}
