package ivf.physics.bridge;

import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.world.ShapeCastHit;

public record SurfaceAttachment(BodyHandle body, String elementId, Vec3 localFeet) {
   public static SurfaceAttachment at(ShapeCastHit contact, Vec3 feet, BodyState pose) {
      return new SurfaceAttachment(contact.body(), contact.elementId(), pose.rotation().conjugate().rotate(feet.subtract(pose.position())));
   }

   public Vec3 displacement(BodyState previous, BodyState current) {
      return current.worldPoint(this.localFeet).subtract(previous.worldPoint(this.localFeet));
   }

   public Vec3 releaseVelocity(BodyState current) {
      return current.pointVelocity(current.worldPoint(this.localFeet));
   }
}
