package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Result;

public final class SettingsResult extends Result<SoftBodySharedSettingsRef> {
   SettingsResult(long resultVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(resultVa) : null;
      this.setVirtualAddress(resultVa, freeingAction);
   }

   public SoftBodySharedSettingsRef get() {
      long resultVa = this.va();
      long refVa = get(resultVa);
      long targetVa = SoftBodySharedSettingsRef.getPtr(refVa);
      SoftBodySharedSettingsRef result;
      if (targetVa == 0L) {
         result = new SoftBodySharedSettingsRef(refVa);
      } else {
         SoftBodySharedSettings target = new SoftBodySharedSettings(targetVa);
         result = new SoftBodySharedSettingsRef(refVa, target);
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
