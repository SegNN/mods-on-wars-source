package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstCollisionGroup;
import ivf.shaded.stephengold.joltjni.readonly.ConstGroupFilter;

public class CollisionGroup extends JoltPhysicsObject implements ConstCollisionGroup {
   public static final int cInvalidGroup = -1;
   public static final int cInvalidSubGroup = -1;

   public CollisionGroup() {
      long groupVa = createDefault();
      this.setVirtualAddress(groupVa, () -> free(groupVa));
   }

   CollisionGroup(JoltPhysicsObject container, long groupVa) {
      super(container, groupVa);
   }

   public CollisionGroup(ConstCollisionGroup original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public CollisionGroup(GroupFilter filter, int groupId, int subGroupId) {
      long filterVa = filter.va();
      long groupVa = createGroup(filterVa, groupId, subGroupId);
      this.setVirtualAddress(groupVa, () -> free(groupVa));
   }

   public CollisionGroup(GroupFilterTableRef filterRef, int groupId, int subGroupId) {
      long filterVa = filterRef.targetVa();
      long groupVa = createGroup(filterVa, groupId, subGroupId);
      this.setVirtualAddress(groupVa, () -> free(groupVa));
   }

   public void set(ConstCollisionGroup source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setGroupFilter(GroupFilter filter) {
      long groupVa = this.va();
      long filterVa = filter.va();
      setGroupFilter(groupVa, filterVa);
   }

   public void setGroupId(int id) {
      long groupVa = this.va();
      setGroupId(groupVa, id);
   }

   public void setSubGroupId(int id) {
      long groupVa = this.va();
      setSubGroupId(groupVa, id);
   }

   @Override
   public ConstGroupFilter getGroupFilter() {
      long groupVa = this.va();
      long filterVa = getGroupFilter(groupVa);
      return GroupFilter.newFilter(filterVa);
   }

   @Override
   public int getGroupId() {
      long groupVa = this.va();
      return getGroupId(groupVa);
   }

   @Override
   public int getSubGroupId() {
      long groupVa = this.va();
      return getSubGroupId(groupVa);
   }

   @Override
   public boolean isEqual(ConstCollisionGroup other) {
      long thisVa = this.va();
      long otherVa = other.targetVa();
      return isEqual(thisVa, otherVa);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native long createGroup(long var0, int var2, int var3);

   private static native void free(long var0);

   private static native long getGroupFilter(long var0);

   private static native int getGroupId(long var0);

   private static native int getSubGroupId(long var0);

   private static native boolean isEqual(long var0, long var2);

   private static native void setGroupFilter(long var0, long var2);

   private static native void setGroupId(long var0, int var2);

   private static native void setSubGroupId(long var0, int var2);
}
