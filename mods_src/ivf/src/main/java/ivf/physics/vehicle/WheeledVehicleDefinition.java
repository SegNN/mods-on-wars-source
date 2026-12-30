package ivf.physics.vehicle;

import ivf.physics.body.RigidPart;
import java.util.HashSet;
import java.util.List;

public record WheeledVehicleDefinition(
   String id, List<RigidPart> fixedParts, List<WheelMount> wheels, double friction, double restitution, AckermannSteering steering
) {
   public WheeledVehicleDefinition(String id, List<RigidPart> fixedParts, List<WheelMount> wheels, double friction, double restitution) {
      this(id, fixedParts, wheels, friction, restitution, null);
   }

   public WheeledVehicleDefinition(
      String id, List<RigidPart> fixedParts, List<WheelMount> wheels, double friction, double restitution, AckermannSteering steering
   ) {
      if (id != null && !id.isBlank()) {
         fixedParts = List.copyOf(fixedParts);
         wheels = List.copyOf(wheels);
         if (fixedParts.isEmpty() || wheels.isEmpty()) {
            throw new IllegalArgumentException("Empty vehicle inventory");
         } else if (Double.isFinite(friction) && !(friction < 0.0) && Double.isFinite(restitution) && !(restitution < 0.0) && !(restitution > 1.0)) {
            HashSet<String> parts = new HashSet<>();
            HashSet<String> mounts = new HashSet<>();

            for (RigidPart part : fixedParts) {
               if (!parts.add(part.id())) {
                  throw new IllegalArgumentException("Duplicate part");
               }
            }

            for (WheelMount wheel : wheels) {
               if (!mounts.add(wheel.id())) {
                  throw new IllegalArgumentException("Duplicate wheel");
               }
            }

            long steered = wheels.stream().filter(w -> w.steering() != null).count();
            if (steered > 0L != (steering != null)) {
               throw new IllegalArgumentException("Steering requires explicit axle geometry");
            } else {
               if (steering != null) {
                  for (WheelMount wheelx : wheels) {
                     double axleZ = steering.rearAxleZ() + (wheelx.steering() != null ? steering.wheelbase() : 0.0);
                     double allowed = 1.0E-6 + (wheelx.steering() != null ? 0.0 : steering.rearHalfSpan());
                     boolean secondSteered = wheelx.steering() != null
                        && wheelx.hub().z() < axleZ
                        && axleZ - wheelx.hub().z() <= steering.steeredSpan() + 1.0E-6;
                     if (Math.abs(wheelx.hub().z() - axleZ) > allowed && !secondSteered) {
                        throw new IllegalArgumentException("Wheel outside Ackermann axles");
                     }
                  }
               }

               this.id = id;
               this.fixedParts = fixedParts;
               this.wheels = wheels;
               this.friction = friction;
               this.restitution = restitution;
               this.steering = steering;
            }
         } else {
            throw new IllegalArgumentException("Vehicle contact coefficients");
         }
      } else {
         throw new IllegalArgumentException("Vehicle ID");
      }
   }
}
