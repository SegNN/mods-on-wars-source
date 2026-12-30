package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Ref;

public final class PhysicsMaterialRef extends Ref {
   public PhysicsMaterialRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   PhysicsMaterialRef(long refVa) {
      assert getPtr(refVa) == 0L;

      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   PhysicsMaterialRef(long refVa, PhysicsMaterial material) {
      assert material != null;

      this.ptr = material;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public PhysicsMaterialSimple getPtrAsSimple() {
      return (PhysicsMaterialSimple)this.ptr;
   }

   void updatePtr() {
      long refVa = this.va();
      long targetVa = getPtr(refVa);
      if (targetVa == 0L) {
         this.ptr = null;
      } else {
         this.ptr = new PhysicsMaterial(targetVa);
      }
   }

   public PhysicsMaterial getPtr() {
      return (PhysicsMaterial)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public PhysicsMaterialRef toRef() {
      PhysicsMaterialRef result;
      if (this.ptr == null) {
         result = new PhysicsMaterialRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         PhysicsMaterial target = (PhysicsMaterial)this.ptr;
         result = new PhysicsMaterialRef(copyVa, target);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   static native long getPtr(long var0);
}
