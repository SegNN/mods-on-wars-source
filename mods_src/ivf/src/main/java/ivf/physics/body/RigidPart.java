package ivf.physics.body;

import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.mass.MassElement;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.Objects;

public record RigidPart(String id, ShapeSpec geometry, double mass, Vec3 position, Quat rotation) {
   public RigidPart(String id, ShapeSpec geometry, double mass, Vec3 position, Quat rotation) {
      if (id != null && !id.isBlank() && Double.isFinite(mass) && !(mass <= 0.0)) {
         Objects.requireNonNull(geometry);
         Objects.requireNonNull(position);
         Objects.requireNonNull(rotation);
         this.id = id;
         this.geometry = geometry;
         this.mass = mass;
         this.position = position;
         this.rotation = rotation;
      } else {
         throw new IllegalArgumentException("Part mass/identity");
      }
   }

   public ShapeChild collision() {
      return new ShapeChild(this.id, this.position, this.rotation, this.geometry);
   }

   public MassElement material() {
      return MassElement.solid(this.id, this.mass, this.position, this.rotation, this.geometry);
   }
}
