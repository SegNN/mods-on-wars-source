package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Ref;

public final class SkeletalAnimationRef extends Ref {
   public SkeletalAnimationRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   SkeletalAnimationRef(long refVa, SkeletalAnimation animation) {
      assert animation != null;

      this.ptr = animation;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public float getDuration() {
      long animationVa = this.targetVa();
      return SkeletalAnimation.getDuration(animationVa);
   }

   public void sample(float time, SkeletonPose storePose) {
      long animationVa = this.targetVa();
      long poseVa = storePose.va();
      SkeletalAnimation.sample(animationVa, time, poseVa);
   }

   void updatePtr() {
      long refVa = this.va();
      long targetVa = getPtr(refVa);
      if (targetVa == 0L) {
         this.ptr = null;
      } else {
         this.ptr = new SkeletalAnimation(targetVa);
      }
   }

   public SkeletalAnimation getPtr() {
      return (SkeletalAnimation)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public SkeletalAnimationRef toRef() {
      SkeletalAnimationRef result;
      if (this.ptr == null) {
         result = new SkeletalAnimationRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         SkeletalAnimation animation = (SkeletalAnimation)this.ptr;
         result = new SkeletalAnimationRef(copyVa, animation);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   private static native long getPtr(long var0);
}
