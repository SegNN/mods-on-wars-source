package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Ref;

public final class ComputeQueueRef extends Ref {
   public ComputeQueueRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   ComputeQueueRef(long refVa) {
      assert getPtr(refVa) == 0L;

      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   ComputeQueueRef(long refVa, ComputeQueue queue) {
      assert queue != null;

      this.ptr = queue;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public ComputeQueue getPtr() {
      return (ComputeQueue)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public ComputeQueueRef toRef() {
      ComputeQueueRef result;
      if (this.ptr == null) {
         result = new ComputeQueueRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         ComputeQueue target = (ComputeQueue)this.ptr;
         result = new ComputeQueueRef(copyVa, target);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   static native long getPtr(long var0);
}
