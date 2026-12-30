package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Array;

public class PhysicsMaterialList extends Array<PhysicsMaterialRef> {
   public PhysicsMaterialList() {
      long listVa = createDefault();
      this.setVirtualAddress(listVa, () -> free(listVa));
   }

   @Override
   public int capacity() {
      long listVa = this.va();
      return capacity(listVa);
   }

   @Override
   public void erase(int startIndex, int stopIndex) {
      long listVa = this.va();
      erase(listVa, startIndex, stopIndex);
   }

   public PhysicsMaterialRef get(int elementIndex) {
      long listVa = this.va();
      long refVa = get(listVa, elementIndex);
      long targetVa = PhysicsMaterialRef.getPtr(refVa);
      PhysicsMaterialRef result;
      if (targetVa == 0L) {
         result = new PhysicsMaterialRef(refVa);
      } else {
         PhysicsMaterial target = new PhysicsMaterial(targetVa);
         result = new PhysicsMaterialRef(refVa, target);
      }

      return result;
   }

   @Override
   public void resize(int numElements) {
      long listVa = this.va();
      resize(listVa, numElements);
   }

   public void set(int elementIndex, PhysicsMaterialRef reference) {
      long listVa = this.va();
      long refVa = reference.va();
      set(listVa, elementIndex, refVa);
   }

   @Override
   public int size() {
      long listVa = this.va();
      return size(listVa);
   }

   private static native int capacity(long var0);

   private static native long createDefault();

   private static native void erase(long var0, int var2, int var3);

   private static native void free(long var0);

   private static native long get(long var0, int var2);

   private static native void resize(long var0, int var2);

   private static native void set(long var0, int var2, long var3);

   private static native int size(long var0);
}
