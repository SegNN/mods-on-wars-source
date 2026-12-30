package ivf.aircraft.heli;

import ivf.physics.math.Vec3;
import java.util.Objects;

public record FuselageData(Vec3 point, Vec3 dragArea, double munkPitch, double munkYaw, double datumPitch) {
   public FuselageData(Vec3 point, Vec3 dragArea, double munkPitch, double munkYaw, double datumPitch) {
      Objects.requireNonNull(point);
      Objects.requireNonNull(dragArea);
      if (!Double.isFinite(datumPitch)) {
         throw new IllegalArgumentException("fuselage datum");
      } else {
         this.point = point;
         this.dragArea = dragArea;
         this.munkPitch = munkPitch;
         this.munkYaw = munkYaw;
         this.datumPitch = datumPitch;
      }
   }

   public FuselageData(Vec3 point, Vec3 dragArea, double munkPitch, double munkYaw) {
      this(point, dragArea, munkPitch, munkYaw, 0.0);
   }

   public FuselageData shifted(Vec3 offset) {
      return new FuselageData(this.point.add(offset), this.dragArea, this.munkPitch, this.munkYaw, this.datumPitch);
   }
}
