package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Ref;

public final class VehicleCollisionTesterCastSphereRef extends Ref {
   public VehicleCollisionTesterCastSphereRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   VehicleCollisionTesterCastSphereRef(long refVa, VehicleCollisionTesterCastSphere target) {
      assert target != null;

      this.ptr = target;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public VehicleCollisionTesterCastSphere getPtr() {
      return (VehicleCollisionTesterCastSphere)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public VehicleCollisionTesterCastSphereRef toRef() {
      VehicleCollisionTesterCastSphereRef result;
      if (this.ptr == null) {
         result = new VehicleCollisionTesterCastSphereRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         VehicleCollisionTesterCastSphere tester = (VehicleCollisionTesterCastSphere)this.ptr;
         result = new VehicleCollisionTesterCastSphereRef(copyVa, tester);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native long getPtr(long var0);
}
