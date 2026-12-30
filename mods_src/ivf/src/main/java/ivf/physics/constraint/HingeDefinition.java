package ivf.physics.constraint;

import ivf.physics.body.BodyHandle;
import ivf.physics.math.Vec3;

public record HingeDefinition(
   String id, BodyHandle bodyA, BodyHandle bodyB, Vec3 anchorA, Vec3 anchorB, Vec3 axisA, Vec3 axisB, double minAngle, double maxAngle, double frictionTorque
) {
   public HingeDefinition(
      String id,
      BodyHandle bodyA,
      BodyHandle bodyB,
      Vec3 anchorA,
      Vec3 anchorB,
      Vec3 axisA,
      Vec3 axisB,
      double minAngle,
      double maxAngle,
      double frictionTorque
   ) {
      if (id != null
         && !id.isBlank()
         && bodyA != null
         && bodyB != null
         && !bodyA.equals(bodyB)
         && anchorA != null
         && anchorB != null
         && axisA != null
         && axisB != null
         && Double.isFinite(minAngle)
         && Double.isFinite(maxAngle)
         && !(minAngle >= maxAngle)
         && !(minAngle > 0.0)
         && !(maxAngle < 0.0)
         && !(minAngle < -Math.PI)
         && !(maxAngle > Math.PI)
         && Double.isFinite(frictionTorque)
         && !(frictionTorque < 0.0)) {
         axisA = axisA.normalized();
         axisB = axisB.normalized();
         this.id = id;
         this.bodyA = bodyA;
         this.bodyB = bodyB;
         this.anchorA = anchorA;
         this.anchorB = anchorB;
         this.axisA = axisA;
         this.axisB = axisB;
         this.minAngle = minAngle;
         this.maxAngle = maxAngle;
         this.frictionTorque = frictionTorque;
      } else {
         throw new IllegalArgumentException("Hinge definition");
      }
   }
}
