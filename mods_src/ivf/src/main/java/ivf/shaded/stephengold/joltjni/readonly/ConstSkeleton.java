package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.StreamOut;

public interface ConstSkeleton extends ConstJoltPhysicsObject {
   boolean areJointsCorrectlyOrdered();

   ConstJoint getJoint(int var1);

   int getJointCount();

   int getJointIndex(String var1);

   ConstJoint[] getJoints();

   void saveBinaryState(StreamOut var1);
}
