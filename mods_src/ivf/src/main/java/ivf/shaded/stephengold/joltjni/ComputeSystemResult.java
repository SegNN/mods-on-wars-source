package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Result;

public final class ComputeSystemResult extends Result<ComputeSystemRef> {
   ComputeSystemResult(long resultVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(resultVa) : null;
      this.setVirtualAddress(resultVa, freeingAction);
   }

   public ComputeSystemRef get() {
      long resultVa = this.va();
      long refVa = get(resultVa);
      long targetVa = ComputeSystemRef.getPtr(refVa);
      ComputeSystemRef result;
      if (targetVa == 0L) {
         result = new ComputeSystemRef(refVa);
      } else {
         ComputeSystem target = new ComputeSystem(targetVa);
         result = new ComputeSystemRef(refVa, target);
      }

      return result;
   }

   private static native void free(long var0);

   private static native long get(long var0);

   @Override
   protected native String getError(long var1);

   @Override
   protected native boolean hasError(long var1);

   @Override
   protected native boolean isValid(long var1);
}
