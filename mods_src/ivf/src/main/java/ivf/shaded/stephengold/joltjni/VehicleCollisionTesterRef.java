package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Ref;

public final class VehicleCollisionTesterRef extends Ref {
   public VehicleCollisionTesterRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   VehicleCollisionTesterRef(long refVa, VehicleCollisionTester tester) {
      assert tester != null;

      this.ptr = tester;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public VehicleCollisionTester getPtr() {
      return (VehicleCollisionTester)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public VehicleCollisionTesterRef toRef() {
      VehicleCollisionTesterRef result;
      if (this.ptr == null) {
         result = new VehicleCollisionTesterRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         VehicleCollisionTester tester = (VehicleCollisionTester)this.ptr;
         result = new VehicleCollisionTesterRef(copyVa, tester);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   private static native long getPtr(long var0);
}
