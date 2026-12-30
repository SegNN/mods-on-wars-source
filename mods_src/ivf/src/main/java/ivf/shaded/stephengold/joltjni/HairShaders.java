package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.RefTarget;

public final class HairShaders extends JoltPhysicsObject implements RefTarget {
   public HairShaders() {
      long shadersVa = createDefault();
      long refVa = toRef(shadersVa);
      this.setVirtualAddress(shadersVa, () -> HairShadersRef.free(refVa));
   }

   public HairShaders(HairShaders original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      long refVa = toRef(copyVa);
      Runnable freeingAction = () -> HairShadersRef.free(refVa);
      this.setVirtualAddress(copyVa, freeingAction);
   }

   public HairShaders init(ComputeSystem computeSystem) {
      long shadersVa = this.va();
      long systemVa = computeSystem.va();
      init(shadersVa, systemVa);
      return this;
   }

   @Override
   public int getRefCount() {
      long shadersVa = this.va();
      return getRefCount(shadersVa);
   }

   @Override
   public void setEmbedded() {
      long shadersVa = this.va();
      setEmbedded(shadersVa);
   }

   public HairShadersRef toRef() {
      long shadersVa = this.va();
      long refVa = toRef(shadersVa);
      return new HairShadersRef(refVa, this);
   }

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native int getRefCount(long var0);

   static native void init(long var0, long var2);

   private static native void setEmbedded(long var0);

   private static native long toRef(long var0);
}
