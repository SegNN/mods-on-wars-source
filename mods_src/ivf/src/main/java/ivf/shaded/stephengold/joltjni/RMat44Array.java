package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.RMat44Arg;

public class RMat44Array extends JoltPhysicsObject {
   private final int length;

   public RMat44Array(int length) {
      assert length > 0 : "length=" + length;

      this.length = length;
      long arrayVa = create(length);
      this.setVirtualAddress(arrayVa, () -> free(arrayVa));
   }

   public RMat44 get(int elementIndex) {
      assert elementIndex >= 0 && elementIndex < this.length : "Out of range:  index=" + elementIndex + " length=" + this.length;

      long arrayVa = this.va();
      long matrixVa = getMatrix(arrayVa, elementIndex);
      return new RMat44(this, matrixVa);
   }

   public int length() {
      return this.length;
   }

   public void set(int elementIndex, RMat44Arg matrix) {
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
