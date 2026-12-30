package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Result;

public final class GroupFilterResult extends Result<GroupFilterRef> {
   GroupFilterResult(long resultVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(resultVa) : null;
      this.setVirtualAddress(resultVa, freeingAction);
   }

   public GroupFilterRef get() {
      long resultVa = this.va();
      long refVa = get(resultVa);
      long targetVa = GroupFilterRef.getPtr(refVa);
      GroupFilterRef result;
      if (targetVa == 0L) {
         result = new GroupFilterRef(refVa);
      } else {
         GroupFilter target = GroupFilter.newFilter(targetVa);
         result = new GroupFilterRef(refVa, target);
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
