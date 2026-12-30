package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Result;

public final class ShapeResult extends Result<ShapeRefC> {
   ShapeResult(long resultVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(resultVa) : null;
      this.setVirtualAddress(resultVa, freeingAction);
   }

   public ShapeRefC get() {
      long resultVa = this.va();
      long refVa = get(resultVa);
      long targetVa = ShapeRefC.getPtr(refVa);
      ShapeRefC result;
      if (targetVa == 0L) {
         result = new ShapeRefC(refVa);
      } else {
         Shape target = Shape.newShape(targetVa);
         result = new ShapeRefC(refVa, target);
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
