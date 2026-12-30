package ivf.aircraft.frame;

import ivf.physics.geometry.ShapeChild;
import java.util.List;
import java.util.Objects;

public record HitboxSpec(String id, HitboxSpec.Kind kind, String carrier, List<ShapeChild> shapes, String animated, int index) {
   public HitboxSpec(String id, HitboxSpec.Kind kind, String carrier, List<ShapeChild> shapes, String animated, int index) {
      Objects.requireNonNull(id);
      Objects.requireNonNull(kind);
      Objects.requireNonNull(carrier);
      shapes = List.copyOf(shapes);
      if (shapes.isEmpty()) {
         throw new IllegalArgumentException("Empty hitbox " + id);
      } else {
         this.id = id;
         this.kind = kind;
         this.carrier = carrier;
         this.shapes = shapes;
         this.animated = animated;
         this.index = index;
      }
   }

   public static enum Kind {
      STRUCTURE,
      CONTROL,
      ENGINE,
      CANOPY,
      SEAT,
      GEAR,
      STATION,
      STORE,
      ROTOR;
   }
}
