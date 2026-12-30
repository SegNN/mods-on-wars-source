package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.Mat44Arg;

public class Mat44Array extends JoltPhysicsObject {
   private final int length;

   public Mat44Array(int length) {
      assert length > 0 : "length=" + length;

      this.length = length;
      long arrayVa = create(length);
      this.setVirtualAddress(arrayVa, () -> free(arrayVa));
   }

   Mat44Array(JoltPhysicsObject container, long arrayVa, int length) {
      super(container, arrayVa);

      assert length > 0 : "length=" + length;

      this.length = length;
   }

   public Mat44 get(int elementIndex) {
      assert elementIndex >= 0 && elementIndex < this.length : "Out of range:  index=" + elementIndex + " length=" + this.length;

      long arrayVa = this.va();
      long matrixVa = getMatrix(arrayVa, elementIndex);
      return new Mat44(this, matrixVa);
   }

   public int length() {
      return this.length;
   }

   public void set(int elementIndex, Mat44Arg matrix) {
      assert elementIndex >= 0 && elementIndex < this.length : "Out of range:  index=" + elementIndex + " length=" + this.length;

      long arrayVa = this.va();
      long matrixVa = matrix.targetVa();
      setMatrix(arrayVa, elementIndex, matrixVa);
   }

   private static native long create(int var0);

   private static native void free(long var0);

   private static native long getMatrix(long var0, int var2);

   private static native void setMatrix(long var0, int var2, long var3);
}
