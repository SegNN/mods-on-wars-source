package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Ref;

public final class GroupFilterRef extends Ref {
   public GroupFilterRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   GroupFilterRef(long refVa) {
      assert getPtr(refVa) == 0L;

      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   GroupFilterRef(long refVa, GroupFilter target) {
      assert target != null;

      this.ptr = target;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public GroupFilterTable getPtrAsTable() {
      return (GroupFilterTable)this.ptr;
   }

   public GroupFilter getPtr() {
      return (GroupFilter)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   @Override
   public Ref toRef() {
      GroupFilterRef result;
      if (this.ptr == null) {
         result = new GroupFilterRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         GroupFilter filter = (GroupFilter)this.ptr;
         result = new GroupFilterRef(copyVa, filter);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   static native long getPtr(long var0);
}
