package ivf.physics.vehicle;

import ivf.physics.body.RigidPart;
import ivf.physics.force.HingeServoSettings;
import java.util.List;
import java.util.Objects;

public record SteeringMount(
   List<RigidPart> carriageParts,
   List<RigidPart> knuckleParts,
   double maximumAngle,
   HingeServoSettings servo,
   int velocityIterations,
   int positionIterations,
   double holdingGain,
   double compactHoldingGain
) {
   public SteeringMount(
      List<RigidPart> carriageParts,
      List<RigidPart> knuckleParts,
      double maximumAngle,
      HingeServoSettings servo,
      int velocityIterations,
      int positionIterations,
      double holdingGain
   ) {
      this(carriageParts, knuckleParts, maximumAngle, servo, velocityIterations, positionIterations, holdingGain, holdingGain);
   }

   public SteeringMount(
      List<RigidPart> carriageParts,
      List<RigidPart> knuckleParts,
      double maximumAngle,
      HingeServoSettings servo,
      int velocityIterations,
      int positionIterations
   ) {
      this(carriageParts, knuckleParts, maximumAngle, servo, velocityIterations, positionIterations, 0.0);
   }

   public SteeringMount(List<RigidPart> carriageParts, List<RigidPart> knuckleParts, double maximumAngle, HingeServoSettings servo) {
      this(carriageParts, knuckleParts, maximumAngle, servo, 128, 16);
   }

   public SteeringMount(
      List<RigidPart> carriageParts,
      List<RigidPart> knuckleParts,
      double maximumAngle,
      HingeServoSettings servo,
      int velocityIterations,
      int positionIterations,
      double holdingGain,
      double compactHoldingGain
   ) {
      carriageParts = List.copyOf(carriageParts);
      knuckleParts = List.copyOf(knuckleParts);
      Objects.requireNonNull(servo);
      if (!carriageParts.isEmpty()
         && !knuckleParts.isEmpty()
         && Double.isFinite(maximumAngle)
         && !(maximumAngle <= 0.0)
         && !(maximumAngle >= Math.PI / 2)
         && Double.isFinite(holdingGain)
         && !(holdingGain < 0.0)
         && !(holdingGain > 20.0)
         && Double.isFinite(compactHoldingGain)
         && !(compactHoldingGain < 0.0)
         && !(compactHoldingGain > 20.0)
         && velocityIterations >= 1
         && velocityIterations <= 255
         && positionIterations >= 1
         && positionIterations <= 255) {
         this.carriageParts = carriageParts;
         this.knuckleParts = knuckleParts;
         this.maximumAngle = maximumAngle;
         this.servo = servo;
         this.velocityIterations = velocityIterations;
         this.positionIterations = positionIterations;
         this.holdingGain = holdingGain;
         this.compactHoldingGain = compactHoldingGain;
      } else {
         throw new IllegalArgumentException("Steering mount inventory/travel");
      }
   }
}
