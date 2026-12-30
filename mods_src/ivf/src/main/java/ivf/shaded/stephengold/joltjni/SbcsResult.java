package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Result;

public final class SbcsResult extends Result<SoftBodyCreationSettings> {
   SbcsResult(long resultVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(resultVa) : null;
      this.setVirtualAddress(resultVa, freeingAction);
   }

   public SoftBodyCreationSettings get() {
      long resultVa = this.va();
      long settingsVa = get(resultVa);
      return new SoftBodyCreationSettings(settingsVa, true);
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
