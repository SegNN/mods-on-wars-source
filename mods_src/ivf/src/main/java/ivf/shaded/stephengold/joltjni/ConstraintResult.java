package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Result;

public final class ConstraintResult extends Result<ConstraintSettingsRef> {
   ConstraintResult(long resultVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(resultVa) : null;
      this.setVirtualAddress(resultVa, freeingAction);
   }

   public ConstraintSettingsRef get() {
      long resultVa = this.va();
      long refVa = get(resultVa);
      long targetVa = ConstraintSettingsRef.getPtr(refVa);
      ConstraintSettingsRef result;
      if (targetVa == 0L) {
         result = new ConstraintSettingsRef(refVa);
      } else {
         ConstraintSettings target = ConstraintSettings.newConstraintSettings(targetVa);
         result = new ConstraintSettingsRef(refVa, target);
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
