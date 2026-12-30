package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.StreamOut;

public interface ConstConstraintSettings extends ConstSerializableObject {
   int getConstraintPriority();

   int getControllerType();

   float getDrawConstraintSize();

   boolean getEnabled();

   int getNumPositionStepsOverride();

   int getNumVelocityStepsOverride();

   void saveBinaryState(StreamOut var1);
}
