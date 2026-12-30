package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstTransformedShape;

public class TransformedShapeArray extends JoltPhysicsObject {
   private final int length;

   public TransformedShapeArray(int length) {
      assert length > 0 : "length=" + length;

      this.length = length;
      long arrayVa = create(length);
      this.setVirtualAddress(arrayVa, () -> free(arrayVa));
   }

   public TransformedShape get(int elementIndex) {
      assert elementIndex >= 0 && elementIndex < this.length : "Out of range:  index=" + elementIndex + " length=" + this.length;

      long arrayVa = this.va();
      long shapeVa = getShape(arrayVa, elementIndex);
      return new TransformedShape(this, shapeVa);
   }

   public int length() {
      return this.length;
   }

   public void set(int elementIndex, ConstTransformedShape shape) {
      assert elementIndex >= 0 && elementIndex < this.length : "Out of range:  index=" + elementIndex + " length=" + this.length;

      long arrayVa = this.va();
      long shapeVa = shape.targetVa();
      setShape(arrayVa, elementIndex, shapeVa);
   }

   private static native long create(int var0);

   private static native void free(long var0);

   private static native long getShape(long var0, int var2);

   private static native void setShape(long var0, int var2, long var3);
}
