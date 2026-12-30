package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Result;

public final class RagdollResult extends Result<RagdollSettingsRef> {
   RagdollResult(long resultVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(resultVa) : null;
      this.setVirtualAddress(resultVa, freeingAction);
   }

   public RagdollSettingsRef get() {
      long resultVa = this.va();
      long refVa = get(resultVa);
      long targetVa = RagdollSettingsRef.getPtr(refVa);
      RagdollSettingsRef result;
      if (targetVa == 0L) {
         result = new RagdollSettingsRef(refVa);
      } else {
         RagdollSettings target = new RagdollSettings(targetVa);
         result = new RagdollSettingsRef(refVa, target);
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
