package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Result;

public final class BcsResult extends Result<BodyCreationSettings> {
   BcsResult(long resultVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(resultVa) : null;
      this.setVirtualAddress(resultVa, freeingAction);
   }

   public BodyCreationSettings get() {
      long resultVa = this.va();
      long settingsVa = get(resultVa);
      return new BodyCreationSettings(settingsVa, true);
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
