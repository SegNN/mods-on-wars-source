package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.RefTarget;

public class ComputeQueue extends NonCopyable implements RefTarget {
   ComputeQueue(long queueVa) {
      long refVa = toRef(queueVa);
      Runnable freeingAction = () -> ComputeQueueRef.free(refVa);
      this.setVirtualAddress(queueVa, freeingAction);
   }

   public void executeAndWait() {
      long queueVa = this.va();
      executeAndWait(queueVa);
   }

   @Override
   public int getRefCount() {
      long queueVa = this.va();
      return getRefCount(queueVa);
   }

   @Override
   public void setEmbedded() {
      long queueVa = this.va();
      setEmbedded(queueVa);
   }

   public ComputeQueueRef toRef() {
      long queueVa = this.va();
      long refVa = toRef(queueVa);
      return new ComputeQueueRef(refVa, this);
   }

   static native void executeAndWait(long var0);

   static native int getRefCount(long var0);

   private static native void setEmbedded(long var0);

   private static native long toRef(long var0);
}
