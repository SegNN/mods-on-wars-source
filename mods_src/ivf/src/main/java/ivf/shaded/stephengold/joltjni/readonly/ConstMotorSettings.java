package ivf.shaded.stephengold.joltjni.readonly;

public interface ConstMotorSettings extends ConstJoltPhysicsObject {
   ConstConstraint getConstraint();

   ConstConstraintSettings getConstraintSettings();

   float getMaxForceLimit();

   float getMaxTorqueLimit();

   float getMinForceLimit();

   float getMinTorqueLimit();

   ConstSpringSettings getSpringSettings();

   boolean isValid();
}
