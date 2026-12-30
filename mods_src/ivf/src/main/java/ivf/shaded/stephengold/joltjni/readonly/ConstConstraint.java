package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.ConstraintSettingsRef;
import ivf.shaded.stephengold.joltjni.StateRecorder;
import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSubType;
import ivf.shaded.stephengold.joltjni.enumerate.EConstraintType;

public interface ConstConstraint extends ConstJoltPhysicsObject {
   int getConstraintPriority();

   ConstraintSettingsRef getConstraintSettings();

   boolean getEnabled();

   int getNumPositionStepsOverride();

   int getNumVelocityStepsOverride();

   EConstraintSubType getSubType();

   EConstraintType getType();

   boolean isActive();

   void saveState(StateRecorder var1);
}
