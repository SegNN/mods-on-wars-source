package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstSkeleton;
import ivf.shaded.stephengold.joltjni.template.RefTarget;

public class Skeleton extends JoltPhysicsObject implements ConstSkeleton, RefTarget {
   public Skeleton() {
      long skeletonVa = createDefault();
      long refVa = toRef(skeletonVa);
      Runnable freeingAction = () -> SkeletonRef.free(refVa);
      this.setVirtualAddress(skeletonVa, freeingAction);
   }

   Skeleton(long skeletonVa) {
      long refVa = toRef(skeletonVa);
      Runnable freeingAction = () -> SkeletonRef.free(refVa);
      this.setVirtualAddress(skeletonVa, freeingAction);
   }

   public int addJoint(String name) {
      long skeletonVa = this.va();
      return addRootJoint(skeletonVa, name);
   }

   public int addJoint(String name, int parentIndex) {
      long skeletonVa = this.va();
      return addJointWithParent(skeletonVa, name, parentIndex);
   }

   public void calculateParentJointIndices() {
      long skeletonVa = this.va();
      calculateParentJointIndices(skeletonVa);
   }

   @Override
   public boolean areJointsCorrectlyOrdered() {
      long skeletonVa = this.va();
      return areJointsCorrectlyOrdered(skeletonVa);
   }

   public Joint getJoint(int jointIndex) {
      long skeletonVa = this.va();
      long resultVa = getJoint(skeletonVa, jointIndex);
      return new Joint(this, resultVa);
   }

   @Override
   public int getJointCount() {
      long skeletonVa = this.va();
      return getJointCount(skeletonVa);
   }

   @Override
   public int getJointIndex(String name) {
      long skeletonVa = this.va();
      return getJointIndex(skeletonVa, name);
   }

   public Joint[] getJoints() {
      long skeletonVa = this.va();
      int numJoints = getJointCount(skeletonVa);
      Joint[] result = new Joint[numJoints];

      for (int i = 0; i < numJoints; i++) {
         long jointVa = getJoint(skeletonVa, i);
         result[i] = new Joint(this, jointVa);
      }

      return result;
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long skeletonVa = this.va();
      long streamVa = stream.va();
      saveBinaryState(skeletonVa, streamVa);
   }

   @Override
   public int getRefCount() {
      long skeletonVa = this.va();
      return getRefCount(skeletonVa);
   }

   @Override
   public void setEmbedded() {
      long skeletonVa = this.va();
      setEmbedded(skeletonVa);
   }

   public SkeletonRef toRef() {
      long skeletonVa = this.va();
      long refVa = toRef(skeletonVa);
      return new SkeletonRef(refVa, this);
   }

   static native int addJointWithParent(long var0, String var2, int var3);

   static native int addRootJoint(long var0, String var2);

   static native boolean areJointsCorrectlyOrdered(long var0);

   private static native void calculateParentJointIndices(long var0);

   private static native long createDefault();

   static native long getJoint(long var0, int var2);

   static native int getJointCount(long var0);

   static native int getJointIndex(long var0, String var2);

   private static native int getRefCount(long var0);

   static native void saveBinaryState(long var0, long var2);

   private static native void setEmbedded(long var0);

   private static native long toRef(long var0);
}
