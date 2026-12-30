package ivf.physics.body;

import ivf.physics.geometry.ShapeChild;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record BodyDefinition(
   String id,
   List<ShapeChild> shapes,
   MassProperties mass,
   Vec3 position,
   Quat rotation,
   Vec3 linearVelocity,
   Vec3 angularVelocity,
   double friction,
   double restitution
) {
   public BodyDefinition(
      String id,
      List<ShapeChild> shapes,
      MassProperties mass,
      Vec3 position,
      Quat rotation,
      Vec3 linearVelocity,
      Vec3 angularVelocity,
      double friction,
      double restitution
   ) {
      if (id != null && !id.isBlank()) {
         shapes = List.copyOf(shapes);
         if (!shapes.isEmpty() && position != null && rotation != null && linearVelocity != null && angularVelocity != null) {
            if (Double.isFinite(friction) && !(friction < 0.0) && Double.isFinite(restitution) && !(restitution < 0.0) && !(restitution > 1.0)) {
               Set<String> ids = new HashSet<>();

               for (ShapeChild shape : shapes) {
                  if (!ids.add(shape.elementId())) {
                     throw new IllegalArgumentException("Duplicate shape ID");
                  }
               }

               if (mass != null) {
                  Set<String> materialIds = new HashSet<>();
                  mass.elements().forEach(e -> materialIds.add(e.id()));
                  if (!materialIds.equals(ids)) {
                     throw new IllegalArgumentException("Each shape needs exactly one material entry");
                  }
               }

               this.id = id;
               this.shapes = shapes;
               this.mass = mass;
               this.position = position;
               this.rotation = rotation;
               this.linearVelocity = linearVelocity;
               this.angularVelocity = angularVelocity;
               this.friction = friction;
               this.restitution = restitution;
            } else {
               throw new IllegalArgumentException("Material coefficients");
            }
         } else {
            throw new IllegalArgumentException("Body definition");
         }
      } else {
         throw new IllegalArgumentException("Body ID");
      }
   }

   public boolean dynamic() {
      return this.mass != null;
   }

   public static BodyDefinition assembled(
      String id, List<RigidPart> parts, Vec3 position, Quat rotation, Vec3 velocity, Vec3 omega, double friction, double restitution
   ) {
      List<RigidPart> copy = List.copyOf(parts);
      return new BodyDefinition(
         id,
         copy.stream().map(RigidPart::collision).toList(),
         MassProperties.from(copy.stream().map(RigidPart::material).toList()),
         position,
         rotation,
         velocity,
         omega,
         friction,
         restitution
      );
   }

   public double radiusBound() {
      Vec3 center = this.dynamic() ? this.mass.center() : Vec3.ZERO;
      return this.shapes.stream().mapToDouble(s -> s.shape().radiusAbout(center.subtract(s.position()))).max().orElseThrow();
   }
}
