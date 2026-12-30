package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstSkeleton;
import ivf.shaded.stephengold.joltjni.readonly.ConstSkeletonPose;
import ivf.shaded.stephengold.joltjni.readonly.RMat44Arg;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import java.nio.DoubleBuffer;

public class SkeletonPose extends JoltPhysicsObject implements ConstSkeletonPose {
   public SkeletonPose() {
      long poseVa = createDefault();
      this.setVirtualAddress(poseVa, () -> free(poseVa));
   }

   public SkeletonPose(ConstSkeletonPose original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public void calculateJointMatrices() {
      long poseVa = this.va();
      calculateJointMatrices(poseVa);
   }

   public void calculateJointStates() {
      long poseVa = this.va();
      calculateJointStates(poseVa);
   }

   public Mat44Array getJointMatrices() {
      long poseVa = this.va();
      long resultVa = getJointMatrices(poseVa);
      int numJoints = getJointCount(poseVa);
      return new Mat44Array(this, resultVa, numJoints);
   }

   public void set(ConstSkeletonPose source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setRootOffset(RVec3Arg offset) {
      long poseVa = this.va();
      double xx = offset.xx();
      double yy = offset.yy();
      double zz = offset.zz();
      setRootOffset(poseVa, xx, yy, zz);
   }

   public void setSkeleton(ConstSkeleton skeleton) {
      long poseVa = this.va();
      long skeletonVa = skeleton.targetVa();
      setSkeleton(poseVa, skeletonVa);
   }

   @Override
   public void calculateLocalSpaceJointMatrices(Mat44Array storeMatrices) {
      long poseVa = this.va();
      long storeMatsVa = storeMatrices.va();
      calculateLocalSpaceJointMatrices(poseVa, storeMatsVa);
   }

   @Override
   public void draw(SkeletonPoseDrawSettings settings, DebugRenderer renderer) {
      this.draw(settings, renderer, RMat44.sIdentity());
   }

   @Override
   public void draw(SkeletonPoseDrawSettings settings, DebugRenderer renderer, RMat44Arg transform) {
      long poseVa = this.va();
      long settingsVa = settings.va();
      long rendererVa = renderer.va();
      long transformVa = transform.targetVa();
      draw(poseVa, settingsVa, rendererVa, transformVa);
   }

   public JointState getJoint(int jointIndex) {
      long poseVa = this.va();
      long stateVa = getJoint(poseVa, jointIndex);
      return new JointState(this, stateVa);
   }

   @Override
   public int getJointCount() {
      long poseVa = this.va();
      return getJointCount(poseVa);
   }

   public Mat44 getJointMatrix(int jointIndex) {
      long poseVa = this.va();
      long resultVa = getJointMatrix(poseVa, jointIndex);
      return new Mat44(this, resultVa);
   }

   @Override
   public RVec3 getRootOffset() {
      long poseVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getRootOffset(poseVa, storeDoubles);
      return new RVec3(storeDoubles);
   }

   @Override
   public ConstSkeleton getSkeleton() {
      long poseVa = this.va();
      long resultVa = getSkeleton(poseVa);
      ConstSkeleton result = new Skeleton(resultVa);
      return result;
   }

   private static native void assign(long var0, long var2);

   private static native void calculateJointMatrices(long var0);

   private static native void calculateJointStates(long var0);

   private static native void calculateLocalSpaceJointMatrices(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void draw(long var0, long var2, long var4, long var6);

   private static native void free(long var0);

   private static native long getJoint(long var0, int var2);

   private static native int getJointCount(long var0);

   private static native long getJointMatrices(long var0);

   private static native long getJointMatrix(long var0, int var2);

   private static native void getRootOffset(long var0, DoubleBuffer var2);

   private static native long getSkeleton(long var0);

   private static native void setRootOffset(long var0, double var2, double var4, double var6);

   private static native void setSkeleton(long var0, long var2);
}
