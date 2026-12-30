package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Ref;

public final class GroupFilterTableRef extends Ref {
   public GroupFilterTableRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   GroupFilterTableRef(long refVa, GroupFilterTable filter) {
      assert filter != null;

      this.ptr = filter;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public void disableCollision(int subGroup1, int subGroup2) {
      long filterVa = this.targetVa();
      GroupFilterTable.disableCollision(filterVa, subGroup1, subGroup2);
   }

   public void enableCollision(int subGroup1, int subGroup2) {
      long filterVa = this.targetVa();
      GroupFilterTable.enableCollision(filterVa, subGroup1, subGroup2);
   }

   void updatePtr() {
      long refVa = this.va();
      long targetVa = getPtr(refVa);
      if (targetVa == 0L) {
         this.ptr = null;
      } else {
         this.ptr = new GroupFilterTable(targetVa);
      }
   }

   public GroupFilterTable getPtr() {
      return (GroupFilterTable)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public GroupFilterTableRef toRef() {
      GroupFilterTableRef result;
      if (this.ptr == null) {
         result = new GroupFilterTableRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         GroupFilterTable filter = (GroupFilterTable)this.ptr;
         result = new GroupFilterTableRef(copyVa, filter);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native long getPtr(long var0);
}
