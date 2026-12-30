package ivf.physics.world;

import ivf.physics.math.Vec3;

public record ContactEvent(
   String bodyA, String elementA, String bodyB, String elementB, Vec3 normal, double penetration, Vec3 relativeVelocity, double reducedMass
) {
   public ContactEvent(String bodyA, String elementA, String bodyB, String elementB, Vec3 normal, double penetration) {
      this(bodyA, elementA, bodyB, elementB, normal, penetration, Vec3.ZERO, 0.0);
   }

   public double closingSpeed() {
      return Math.max(0.0, this.relativeVelocity.dot(this.normal));
   }

   public double slidingSpeed() {
      double v = this.relativeVelocity.dot(this.normal);
      return Math.sqrt(Math.max(0.0, this.relativeVelocity.lengthSquared() - v * v));
   }
}
