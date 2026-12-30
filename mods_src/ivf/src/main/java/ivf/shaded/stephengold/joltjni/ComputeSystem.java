package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.RefTarget;

public final class ComputeSystem extends NonCopyable implements RefTarget {
   ComputeSystem(long systemVa) {
      long refVa = toRef(systemVa);
      Runnable freeingAction = () -> ComputeSystemRef.free(refVa);
      this.setVirtualAddress(systemVa, freeingAction);
   }

   public ComputeQueueResult createComputeQueue() {
      long systemVa = this.va();
      long resultVa = createComputeQueue(systemVa);
      return new ComputeQueueResult(resultVa, true);
   }

   public static ComputeSystemResult createComputeSystem() {
      long callbackVa = Jolt.getAssertCallback();
      Jolt.installIgnoreAssertCallback();
      long resultVa = createSystemGpu();
      Jolt.installAssertCallback(callbackVa);
      return new ComputeSystemResult(resultVa, true);
   }

   public static ComputeSystemResult createComputeSystemCpu() {
      long resultVa = createSystemCpu();
      return new ComputeSystemResult(resultVa, true);
   }

   public Rtti getRtti() {
      long systemRa = this.va();
      long resultVa = getRtti(systemRa);
      return new Rtti(resultVa);
   }

   public static void hairRegisterShaders(ComputeSystem system) {
      long systemVa = system.va();
      long rttiVa = getRtti(systemVa);
      if (Rtti.getName(rttiVa).equals("ComputeSystemCPU")) {
         hairRegisterShaders(systemVa);
      }
   }

   public void setShaderLoader(Loader loader) {
      long systemVa = this.va();
      long loaderVa = loader.va();
      setShaderLoader(systemVa, loaderVa);
   }

   @Override
   public int getRefCount() {
      long systemVa = this.va();
      return getRefCount(systemVa);
   }

   @Override
   public void setEmbedded() {
      long systemVa = this.va();
      setEmbedded(systemVa);
   }

   public ComputeSystemRef toRef() {
      long systemVa = this.va();
      long refVa = toRef(systemVa);
      return new ComputeSystemRef(refVa, this);
   }

   private static native long createComputeQueue(long var0);

   private static native long createSystemCpu();

   private static native long createSystemGpu();

   private static native int getRefCount(long var0);

   static native long getRtti(long var0);

   private static native void hairRegisterShaders(long var0);

   private static native void setEmbedded(long var0);

   private static native void setShaderLoader(long var0, long var2);

   private static native long toRef(long var0);
}
