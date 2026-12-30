package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsMaterial;

public final class PhysicsMaterialRefC extends JoltPhysicsObject {
   private ConstPhysicsMaterial ptr;

   public PhysicsMaterialRefC() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   PhysicsMaterialRefC(long refVa) {
      assert getPtr(refVa) == 0L;

      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   PhysicsMaterialRefC(long refVa, ConstPhysicsMaterial material) {
      assert material != null;

      this.ptr = material;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public ConstPhysicsMaterial getPtr() {
      return this.ptr;
   }

   @Override
   public long targetVa() {
      assert this.ptr != null;

      long result = this.targetVaOrZero();

      assert result != 0L;

      return result;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.ptr.targetVaOrZero());

      return result;
   }

   private static native long createDefault();

   private static native void free(long var0);

   static native long getPtr(long var0);
}
