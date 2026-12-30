package ivf.physics.geometry;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.Objects;

public record ShapeChild(String elementId, Vec3 position, Quat rotation, ShapeSpec shape) {
   public ShapeChild(String elementId, Vec3 position, Quat rotation, ShapeSpec shape) {
      if (elementId != null && !elementId.isBlank()) {
         Objects.requireNonNull(position);
         Objects.requireNonNull(rotation);
         Objects.requireNonNull(shape);
         this.elementId = elementId;
         this.position = position;
         this.rotation = rotation;
         this.shape = shape;
      } else {
         throw new IllegalArgumentException("Missing element ID");
      }
   }
}
