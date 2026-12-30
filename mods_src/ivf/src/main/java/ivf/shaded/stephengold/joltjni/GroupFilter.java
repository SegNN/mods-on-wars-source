package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstCollisionGroup;
import ivf.shaded.stephengold.joltjni.readonly.ConstGroupFilter;
import ivf.shaded.stephengold.joltjni.template.Ref;

public class GroupFilter extends SerializableObject implements ConstGroupFilter {
   GroupFilter() {
   }

   static GroupFilter newFilter(long filterVa) {
      if (filterVa == 0L) {
         return null;
      } else {
         long rttiVa = SerializableObject.getRtti(filterVa);
         String typeName = Rtti.getName(rttiVa);
         byte var7 = -1;
         switch (typeName.hashCode()) {
            case 262744919:
               if (typeName.equals("GroupFilterTable")) {
                  var7 = 0;
               }
            default:
               switch (var7) {
                  case 0:
                     GroupFilter result = new GroupFilterTable(filterVa);
                     return result;
                  default:
                     throw new IllegalArgumentException("typeName = " + typeName);
               }
         }
      }
   }

   public static GroupFilterResult sRestoreFromBinaryState(StreamIn stream) {
      long streamVa = stream.va();
      long resultVa = sRestoreFromBinaryState(streamVa);
      return new GroupFilterResult(resultVa, true);
   }

   protected final void setVirtualAddressAsCoOwner(long filterVa) {
      long refVa = toRef(filterVa);
      Runnable freeingAction = () -> GroupFilterRef.free(refVa);
      this.setVirtualAddress(filterVa, freeingAction);
   }

   @Override
   public boolean canCollide(ConstCollisionGroup group1, ConstCollisionGroup group2) {
      long filterVa = this.va();
      long group1Va = group1.targetVa();
      long group2Va = group2.targetVa();
      return canCollide(filterVa, group1Va, group2Va);
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long filterVa = this.va();
      long streamVa = stream.va();
      saveBinaryState(filterVa, streamVa);
   }

   @Override
   public int getRefCount() {
      long filterVa = this.va();
      return getRefCount(filterVa);
   }

   @Override
   public void setEmbedded() {
      long filterVa = this.va();
      setEmbedded(filterVa);
   }

   @Override
   public Ref toRef() {
      long filterVa = this.va();
      long copyVa = toRef(filterVa);
      Ref result = new GroupFilterRef(copyVa, this);
      return result;
   }

   private static native boolean canCollide(long var0, long var2, long var4);

   private static native int getRefCount(long var0);

   private static native void saveBinaryState(long var0, long var2);

   private static native void setEmbedded(long var0);

   private static native long sRestoreFromBinaryState(long var0);

   static native long toRef(long var0);
}
