package ivf.humvee;

import ivf.physics.math.Vec3;
import java.util.Objects;

public record RiderCrash(RiderCrash.Kind kind, double speed, double deltaV, Vec3 velocityBefore) {
   public RiderCrash(RiderCrash.Kind kind, double speed, double deltaV, Vec3 velocityBefore) {
      Objects.requireNonNull(kind);
      Objects.requireNonNull(velocityBefore);
      if (Double.isFinite(speed) && Double.isFinite(deltaV)) {
         this.kind = kind;
         this.speed = speed;
         this.deltaV = deltaV;
         this.velocityBefore = velocityBefore;
      } else {
         throw new IllegalArgumentException("Rider crash");
      }
   }

   public static enum Kind {
      QUAD_IMPACT,
      QUAD_OVERTURNED,
      CAR_FRONTAL;
   }
}
