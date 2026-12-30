package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Ref;

public final class VehicleCollisionTesterRayRef extends Ref {
   public VehicleCollisionTesterRayRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   VehicleCollisionTesterRayRef(long refVa, VehicleCollisionTesterRay target) {
      assert target != null;

      this.ptr = target;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public VehicleCollisionTesterRay getPtr() {
      return (VehicleCollisionTesterRay)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public VehicleCollisionTesterRayRef toRef() {
      VehicleCollisionTesterRayRef result;
      if (this.ptr == null) {
         result = new VehicleCollisionTesterRayRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         VehicleCollisionTesterRay target = (VehicleCollisionTesterRay)this.ptr;
         result = new VehicleCollisionTesterRayRef(copyVa, target);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native long getPtr(long var0);
}
