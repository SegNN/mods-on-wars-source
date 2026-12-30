package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstShapeSettings;

public final class ShapeSettingsRefC extends JoltPhysicsObject {
   private ConstShapeSettings ptr;

   public ShapeSettingsRefC() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   ShapeSettingsRefC(long refVa, ConstShapeSettings target) {
      assert target != null;

      this.ptr = target;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public ConstShapeSettings getPtr() {
      return this.ptr;
   }

   public ShapeSettingsRefC toRefC() {
      long refVa = this.va();
      long copyVa = copy(refVa);
      ShapeSettingsRefC result;
      if (this.ptr == null) {
         result = new ShapeSettingsRefC();
      } else {
         result = new ShapeSettingsRefC(copyVa, this.ptr);
      }

      return result;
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

   private static native long copy(long var0);

   private static native void free(long var0);

   private static native long getPtr(long var0);
}
