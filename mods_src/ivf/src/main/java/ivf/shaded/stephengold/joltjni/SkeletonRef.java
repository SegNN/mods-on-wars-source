package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstSkeleton;
import ivf.shaded.stephengold.joltjni.template.Ref;

public final class SkeletonRef extends Ref implements ConstSkeleton {
   public SkeletonRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   SkeletonRef(long refVa, Skeleton skeleton) {
      assert skeleton != null;

      this.ptr = skeleton;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   void updatePtr() {
      long refVa = this.va();
      long targetVa = getPtr(refVa);
      if (targetVa == 0L) {
         this.ptr = null;
      } else {
         this.ptr = new Skeleton(targetVa);
      }
   }

   @Override
   public boolean areJointsCorrectlyOrdered() {
      long skeletonVa = this.targetVa();
      return Skeleton.areJointsCorrectlyOrdered(skeletonVa);
   }

   public Joint getJoint(int jointIndex) {
      long skeletonVa = this.targetVa();
      long resultVa = Skeleton.getJoint(skeletonVa, jointIndex);
      return new Joint(this, resultVa);
   }

   @Override
   public int getJointCount() {
      long skeletonVa = this.targetVa();
      return Skeleton.getJointCount(skeletonVa);
   }

   @Override
   public int getJointIndex(String name) {
      long skeletonVa = this.targetVa();
      return Skeleton.getJointIndex(skeletonVa, name);
   }

   public Joint[] getJoints() {
      long skeletonVa = this.targetVa();
      int numJoints = Skeleton.getJointCount(skeletonVa);
      Joint[] result = new Joint[numJoints];

      for (int i = 0; i < numJoints; i++) {
         long jointVa = Skeleton.getJoint(skeletonVa, i);
         result[i] = new Joint(this, jointVa);
      }

      return result;
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long skeletonVa = this.targetVa();
      long streamVa = stream.va();
      Skeleton.saveBinaryState(skeletonVa, streamVa);
   }

   public Skeleton getPtr() {
      return (Skeleton)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public SkeletonRef toRef() {
      SkeletonRef result;
      if (this.ptr == null) {
         result = new SkeletonRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         Skeleton skeleton = (Skeleton)this.ptr;
         result = new SkeletonRef(copyVa, skeleton);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   private static native long getPtr(long var0);
}
