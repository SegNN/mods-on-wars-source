package ivf.physics.force;

public record HingeServoSettings(double stiffness, double damping, double maximumTorque) {
   public HingeServoSettings(double stiffness, double damping, double maximumTorque) {
      if (Double.isFinite(stiffness)
         && Double.isFinite(damping)
         && Double.isFinite(maximumTorque)
         && !(stiffness <= 0.0)
         && !(damping < 0.0)
         && !(maximumTorque <= 0.0)) {
         this.stiffness = stiffness;
         this.damping = damping;
         this.maximumTorque = maximumTorque;
      } else {
         throw new IllegalArgumentException("Angular actuator parameters");
      }
   }
}
