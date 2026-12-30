package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Ref;

public final class VehicleCollisionTesterCastCylinderRef extends Ref {
   public VehicleCollisionTesterCastCylinderRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   VehicleCollisionTesterCastCylinderRef(long refVa, VehicleCollisionTesterCastCylinder tester) {
      assert tester != null;

      this.ptr = tester;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public VehicleCollisionTesterCastCylinder getPtr() {
      return (VehicleCollisionTesterCastCylinder)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public VehicleCollisionTesterCastCylinderRef toRef() {
      VehicleCollisionTesterCastCylinderRef result;
      if (this.ptr == null) {
         result = new VehicleCollisionTesterCastCylinderRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         VehicleCollisionTesterCastCylinder tester = (VehicleCollisionTesterCastCylinder)this.ptr;
         result = new VehicleCollisionTesterCastCylinderRef(copyVa, tester);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native long getPtr(long var0);
}
