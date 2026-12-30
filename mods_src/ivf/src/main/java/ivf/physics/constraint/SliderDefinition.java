package ivf.physics.constraint;

import ivf.physics.body.BodyHandle;
import ivf.physics.math.Vec3;

public record SliderDefinition(
   String id, BodyHandle bodyA, BodyHandle bodyB, Vec3 anchorA, Vec3 anchorB, Vec3 axisA, Vec3 axisB, double minTravel, double maxTravel
) {
   public SliderDefinition(
      String id, BodyHandle bodyA, BodyHandle bodyB, Vec3 anchorA, Vec3 anchorB, Vec3 axisA, Vec3 axisB, double minTravel, double maxTravel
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
         && Double.isFinite(minTravel)
         && Double.isFinite(maxTravel)
         && !(minTravel > 0.0)
         && !(maxTravel < 0.0)
         && !(minTravel > maxTravel)) {
         axisA = axisA.normalized();
         axisB = axisB.normalized();
         this.id = id;
         this.bodyA = bodyA;
         this.bodyB = bodyB;
         this.anchorA = anchorA;
         this.anchorB = anchorB;
         this.axisA = axisA;
         this.axisB = axisB;
         this.minTravel = minTravel;
         this.maxTravel = maxTravel;
      } else {
         throw new IllegalArgumentException("Slider definition");
      }
   }
}
