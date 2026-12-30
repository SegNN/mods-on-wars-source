package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.TwoBodyConstraintSettings;

public interface ConstConnectedConstraint extends ConstJoltPhysicsObject {
   int getBody1();

   int getBody2();

   TwoBodyConstraintSettings getSettings();
}
