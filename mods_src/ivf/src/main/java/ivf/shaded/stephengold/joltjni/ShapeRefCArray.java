package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstShape;

public class ShapeRefCArray extends JoltPhysicsObject {
   private final int length;

   public ShapeRefCArray(int length) {
      assert length > 0 : "length=" + length;

      this.length = length;
      long arrayVa = create(length);
      this.setVirtualAddress(arrayVa, () -> free(arrayVa));
   }

   public ShapeRefC get(int elementIndex) {
      assert elementIndex >= 0 && elementIndex < this.length : "Out of range:  index=" + elementIndex + " length=" + this.length;

      long arrayVa = this.va();
      long refVa = getRef(arrayVa, elementIndex);
      long targetVa = ShapeRefC.getPtr(refVa);
      ShapeRefC result;
      if (targetVa == 0L) {
         result = new ShapeRefC();
      } else {
         long copyVa = ShapeRefC.copy(refVa);
         ConstShape target = Shape.newShape(targetVa);
         result = new ShapeRefC(copyVa, target);
      }

      return result;
   }

   public int length() {
      return this.length;
   }

   public void set(int elementIndex, ShapeRefC ref) {
      assert elementIndex >= 0 && elementIndex < this.length : "Out of range:  index=" + elementIndex + " length=" + this.length;

      long arrayVa = this.va();
      long refVa = ref.va();
      setRef(arrayVa, elementIndex, refVa);
   }

   private static native long create(int var0);

   private static native void free(long var0);

   private static native long getRef(long var0, int var2);

   private static native void setRef(long var0, int var2, long var3);
}
