package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.DebugRenderer;
import ivf.shaded.stephengold.joltjni.Mat44Array;
import ivf.shaded.stephengold.joltjni.RVec3;
import ivf.shaded.stephengold.joltjni.SkeletonPoseDrawSettings;

public interface ConstSkeletonPose extends ConstJoltPhysicsObject {
   void calculateLocalSpaceJointMatrices(Mat44Array var1);

   void draw(SkeletonPoseDrawSettings var1, DebugRenderer var2);

   void draw(SkeletonPoseDrawSettings var1, DebugRenderer var2, RMat44Arg var3);

   ConstJointState getJoint(int var1);

   int getJointCount();

   Mat44Arg getJointMatrix(int var1);

   RVec3 getRootOffset();

   ConstSkeleton getSkeleton();
}
