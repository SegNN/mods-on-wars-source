package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.RefTarget;

public class SkeletalAnimation extends JoltPhysicsObject implements RefTarget {
   SkeletalAnimation(long animationVa) {
      long refVa = toRef(animationVa);
      Runnable freeingAction = () -> SkeletalAnimationRef.free(refVa);
      this.setVirtualAddress(animationVa, freeingAction);
   }

   public float getDuration() {
      long animationVa = this.va();
      return getDuration(animationVa);
   }

   public void sample(float time, SkeletonPose storePose) {
      long animationVa = this.va();
      long poseVa = storePose.va();
      sample(animationVa, time, poseVa);
   }

   @Override
   public int getRefCount() {
      long animationVa = this.va();
      return getRefCount(animationVa);
   }

   @Override
   public void setEmbedded() {
      long animationVa = this.va();
      setEmbedded(animationVa);
   }

   public SkeletalAnimationRef toRef() {
      long animationVa = this.va();
      long refVa = toRef(animationVa);
      return new SkeletalAnimationRef(refVa, this);
   }

   static native float getDuration(long var0);

   private static native int getRefCount(long var0);

   static native void sample(long var0, float var2, long var3);

   private static native void setEmbedded(long var0);

   private static native long toRef(long var0);
}
