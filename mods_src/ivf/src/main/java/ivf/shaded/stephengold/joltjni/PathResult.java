package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Result;

public final class PathResult extends Result<PathConstraintPathRef> {
   PathResult(long resultVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(resultVa) : null;
      this.setVirtualAddress(resultVa, freeingAction);
   }

   public PathConstraintPathRef get() {
      long resultVa = this.va();
      long pathRefVa = get(resultVa);
      long targetVa = PathConstraintPathRef.getPtr(pathRefVa);
      PathConstraintPathRef result;
      if (targetVa == 0L) {
         result = new PathConstraintPathRef();
      } else {
         long copyRefVa = PathConstraintPathRef.copy(pathRefVa);
         PathConstraintPath target = PathConstraintPath.newPath(targetVa);
         result = new PathConstraintPathRef(copyRefVa, target);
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
