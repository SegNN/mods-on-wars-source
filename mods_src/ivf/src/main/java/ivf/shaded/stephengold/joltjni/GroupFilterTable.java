package ivf.shaded.stephengold.joltjni;

public class GroupFilterTable extends GroupFilter {
   public GroupFilterTable() {
      this(0);
   }

   public GroupFilterTable(GroupFilterTable original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa);
   }

   public GroupFilterTable(int numSubGroups) {
      long filterVa = createFilter(numSubGroups);
      this.setVirtualAddressAsCoOwner(filterVa);
   }

   GroupFilterTable(long filterVa) {
      this.setVirtualAddressAsCoOwner(filterVa);
   }

   public void disableCollision(int subGroup1, int subGroup2) {
      if (subGroup1 == subGroup2) {
         throw new IllegalArgumentException("subgroups must be distinct");
      } else {
         long filterVa = this.va();
         disableCollision(filterVa, subGroup1, subGroup2);
      }
   }

   public void enableCollision(int subGroup1, int subGroup2) {
      if (subGroup1 == subGroup2) {
         throw new IllegalArgumentException("subgroups must be distinct");
      } else {
         long filterVa = this.va();
         enableCollision(filterVa, subGroup1, subGroup2);
      }
   }

   public void set(GroupFilterTable source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public GroupFilterTableRef toRef() {
      long filterVa = this.va();
      long refVa = GroupFilter.toRef(filterVa);
      return new GroupFilterTableRef(refVa, this);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createFilter(int var0);

   static native void disableCollision(long var0, int var2, int var3);

   static native void enableCollision(long var0, int var2, int var3);
}
