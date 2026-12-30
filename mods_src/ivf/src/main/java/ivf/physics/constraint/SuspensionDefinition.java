package ivf.physics.constraint;

import ivf.physics.body.BodyHandle;
import ivf.physics.math.Vec3;

public record SuspensionDefinition(String id, BodyHandle chassis, BodyHandle wheel, Vec3 chassisAnchor, Vec3 wheelAnchor, double minTravel, double maxTravel) {
   public SuspensionDefinition(String id, BodyHandle chassis, BodyHandle wheel, Vec3 chassisAnchor, Vec3 wheelAnchor, double minTravel, double maxTravel) {
      if (id != null
         && !id.isBlank()
         && chassis != null
         && wheel != null
         && !chassis.equals(wheel)
         && chassisAnchor != null
         && wheelAnchor != null
         && Double.isFinite(minTravel)
         && Double.isFinite(maxTravel)
         && !(minTravel > 0.0)
         && !(maxTravel < 0.0)
         && !(minTravel >= maxTravel)) {
         this.id = id;
         this.chassis = chassis;
         this.wheel = wheel;
         this.chassisAnchor = chassisAnchor;
         this.wheelAnchor = wheelAnchor;
         this.minTravel = minTravel;
         this.maxTravel = maxTravel;
      } else {
         throw new IllegalArgumentException("Suspension definition");
      }
   }
}
