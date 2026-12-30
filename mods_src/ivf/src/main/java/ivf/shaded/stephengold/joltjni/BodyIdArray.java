package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstBodyIdArray;
import java.nio.IntBuffer;
import java.util.List;

public class BodyIdArray extends JoltPhysicsObject implements ConstBodyIdArray {
   private final int length;

   public BodyIdArray(int length) {
      assert length > 0 : "length=" + length;

      this.length = length;
      long arrayVa = create(length);
      this.setVirtualAddress(arrayVa, () -> free(arrayVa));
   }

   public BodyIdArray(int... idArray) {
      this.length = idArray.length;

      assert this.length > 0 : "length=" + this.length;

      IntBuffer intBuffer = Jolt.newDirectIntBuffer(this.length);
      intBuffer.put(idArray);
      long arrayVa = createFromBuffer(intBuffer);
      this.setVirtualAddress(arrayVa, () -> free(arrayVa));
   }

   public BodyIdArray(IntBuffer idBuffer) {
      assert idBuffer.isDirect();

      this.length = idBuffer.capacity();

      assert this.length > 0 : "length=" + this.length;

      long arrayVa = createFromBuffer(idBuffer);
      this.setVirtualAddress(arrayVa, () -> free(arrayVa));
   }

   public BodyIdArray(List<Integer> idList) {
      this.length = idList.size();

      assert this.length > 0 : "length=" + this.length;

      IntBuffer intBuffer = Jolt.newDirectIntBuffer(this.length);

      for (int bodyId : idList) {
         intBuffer.put(bodyId);
      }

      long arrayVa = createFromBuffer(intBuffer);
      this.setVirtualAddress(arrayVa, () -> free(arrayVa));
   }

   BodyIdArray(JoltPhysicsObject container, long arrayVa, int length) {
      super(container, arrayVa);

      assert length > 0 : "length=" + length;

      this.length = length;
   }

   public void set(int elementIndex, int bodyId) {
      assert elementIndex >= 0 && elementIndex < this.length : "Out of range:  index=" + elementIndex + " length=" + this.length;

      long arrayVa = this.va();
      setId(arrayVa, elementIndex, bodyId);
   }

   @Override
   public int get(int elementIndex) {
      assert elementIndex >= 0 && elementIndex < this.length : "Out of range:  index=" + elementIndex + " length=" + this.length;

      long arrayVa = this.va();
      return getId(arrayVa, elementIndex);
   }

   @Override
   public int length() {
      return this.length;
   }

   private static native long create(int var0);

   private static native long createFromBuffer(IntBuffer var0);

   private static native void free(long var0);

   private static native int getId(long var0, int var2);

   private static native void setId(long var0, int var2, int var3);
}
