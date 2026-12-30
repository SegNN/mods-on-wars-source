package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstIndexedTriangleNoMaterial;
import java.nio.IntBuffer;

public class IndexedTriangleNoMaterial extends JoltPhysicsObject implements ConstIndexedTriangleNoMaterial {
   public IndexedTriangleNoMaterial() {
      this(0, 0, 0);
   }

   IndexedTriangleNoMaterial(boolean dummy) {
   }

   public IndexedTriangleNoMaterial(ConstIndexedTriangleNoMaterial original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      Runnable freeingAction = () -> free(copyVa);
      this.setVirtualAddress(copyVa, freeingAction);
   }

   public IndexedTriangleNoMaterial(int vi0, int vi1, int vi2) {
      long triangleVa = createIndexedTriangleNoMaterial(vi0, vi1, vi2);
      this.setVirtualAddress(triangleVa, () -> free(triangleVa));
   }

   IndexedTriangleNoMaterial(JoltPhysicsObject container, long triangleVa) {
      super(container, triangleVa);
   }

   public void set(ConstIndexedTriangleNoMaterial source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setIdx(int cornerIndex, int meshVertexIndex) {
      long triangleVa = this.va();
      setIdx(triangleVa, cornerIndex, meshVertexIndex);
   }

   @Override
   public int getIdx(int cornerIndex) {
      long triangleVa = this.va();
      return getIdx(triangleVa, cornerIndex);
   }

   @Override
   public boolean isEqual(ConstIndexedTriangleNoMaterial other) {
      long thisVa = this.va();
      long otherVa = other.targetVa();
      return isEqual(thisVa, otherVa);
   }

   @Override
   public void put(IntBuffer storeBuffer) {
      long triangleVa = this.va();
      int vi0 = getIdx(triangleVa, 0);
      storeBuffer.put(vi0);
      int vi1 = getIdx(triangleVa, 1);
      storeBuffer.put(vi1);
      int vi2 = getIdx(triangleVa, 2);
      storeBuffer.put(vi2);
   }

   final void setVirtualAddressAsOwner(long triangleVa) {
      Runnable freeingAction = () -> free(triangleVa);
      this.setVirtualAddress(triangleVa, freeingAction);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createIndexedTriangleNoMaterial(int var0, int var1, int var2);

   private static native void free(long var0);

   private static native int getIdx(long var0, int var2);

   private static native boolean isEqual(long var0, long var2);

   private static native void setIdx(long var0, int var2, int var3);
}
