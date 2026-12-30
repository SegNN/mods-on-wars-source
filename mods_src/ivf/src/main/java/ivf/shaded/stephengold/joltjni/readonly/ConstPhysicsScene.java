package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.StreamOut;

public interface ConstPhysicsScene extends ConstJoltPhysicsObject {
   ConstBodyCreationSettings[] getBodies();

   ConstConnectedConstraint[] getConstraints();

   int getNumBodies();

   int getNumConstraints();

   int getNumSoftBodies();

   ConstSoftBodyCreationSettings[] getSoftBodies();

   void saveBinaryState(StreamOut var1, boolean var2, boolean var3);
}
