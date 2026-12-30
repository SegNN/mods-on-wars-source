package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Result;

public final class PhysicsMaterialResult extends Result<PhysicsMaterialRefC> {
   PhysicsMaterialResult(long resultVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(resultVa) : null;
      this.setVirtualAddress(resultVa, freeingAction);
   }

   public PhysicsMaterialRefC get() {
      long resultVa = this.va();
      long refVa = get(resultVa);
      long targetVa = PhysicsMaterialRefC.getPtr(refVa);
      PhysicsMaterialRefC result;
      if (targetVa == 0L) {
         result = new PhysicsMaterialRefC(refVa);
      } else {
         PhysicsMaterial target = new PhysicsMaterial(targetVa);
         result = new PhysicsMaterialRefC(refVa, target);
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
