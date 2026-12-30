package ivf.physics.constraint;

import ivf.physics.body.BodyHandle;
import ivf.physics.math.Vec3;

public record CompliantJointDefinition(String id, BodyHandle bodyA, BodyHandle bodyB, Vec3 worldAnchor, Vec3 axisX, Vec3 axisY, Vec3 stiffness, Vec3 damping) {
   public CompliantJointDefinition(String id, BodyHandle bodyA, BodyHandle bodyB, Vec3 worldAnchor, Vec3 axisX, Vec3 axisY, Vec3 stiffness, Vec3 damping) {
      if (id != null
         && !id.isBlank()
         && bodyA != null
         && bodyB != null
         && !bodyA.equals(bodyB)
         && worldAnchor != null
         && axisX != null
         && axisY != null
         && stiffness != null
         && damping != null) {
         if (stiffness.x() > 0.0
            && stiffness.y() > 0.0
            && stiffness.z() > 0.0
            && Double.isFinite(stiffness.x() + stiffness.y() + stiffness.z())
            && damping.x() >= 0.0
            && damping.y() >= 0.0
            && damping.z() >= 0.0
            && Double.isFinite(damping.x() + damping.y() + damping.z())) {
            axisX = axisX.normalized();
            Vec3 y = axisY.subtract(axisX.multiply(axisY.dot(axisX)));
            if (y.length() < 1.0E-6) {
               throw new IllegalArgumentException("Compliant joint axes are parallel");
            } else {
               axisY = y.normalized();
               this.id = id;
               this.bodyA = bodyA;
               this.bodyB = bodyB;
               this.worldAnchor = worldAnchor;
               this.axisX = axisX;
               this.axisY = axisY;
               this.stiffness = stiffness;
               this.damping = damping;
            }
         } else {
            throw new IllegalArgumentException("Compliant joint stiffness/damping");
         }
      } else {
         throw new IllegalArgumentException("Compliant joint definition");
      }
   }

   public Vec3 axisZ() {
      return this.axisX.cross(this.axisY);
   }
}
