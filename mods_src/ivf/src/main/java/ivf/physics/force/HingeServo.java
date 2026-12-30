package ivf.physics.force;

import ivf.physics.body.BodyState;
import ivf.physics.constraint.HingeDefinition;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.Objects;

public record HingeServo(HingeDefinition hinge, HingeServoSettings settings, double targetAngle) {
   public HingeServo(HingeDefinition hinge, HingeServoSettings settings, double targetAngle) {
      Objects.requireNonNull(hinge);
      Objects.requireNonNull(settings);
      if (Double.isFinite(targetAngle) && !(targetAngle < hinge.minAngle()) && !(targetAngle > hinge.maxAngle())) {
         this.hinge = hinge;
         this.settings = settings;
         this.targetAngle = targetAngle;
      } else {
         throw new IllegalArgumentException("Actuator target outside hinge travel");
      }
   }

   public double requestedTorque(PhysicsWorld world) {
      BodyState a = world.state(this.hinge.bodyA());
      BodyState b = world.state(this.hinge.bodyB());
      Vec3 axis = a.rotation().rotate(this.hinge.axisA());
      double relativeSpeed = b.angularVelocity().subtract(a.angularVelocity()).dot(axis);
      double requested = this.settings.stiffness() * (this.targetAngle - world.hingeAngle(this.hinge.id())) - this.settings.damping() * relativeSpeed;
      return Math.max(-this.settings.maximumTorque(), Math.min(this.settings.maximumTorque(), requested));
   }
}
