package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstIndexedTriangle;

public final class IndexedTriangle extends IndexedTriangleNoMaterial implements ConstIndexedTriangle {
   public IndexedTriangle() {
      this(0, 0, 0, 0);
   }

   public IndexedTriangle(int vi0, int vi1, int vi2) {
      this(vi0, vi1, vi2, 0);
   }

   public IndexedTriangle(int vi0, int vi1, int vi2, int materialIndex) {
      super(false);
      long triangleVa = createIndexedTriangle(vi0, vi1, vi2, materialIndex);
      this.setVirtualAddressAsOwner(triangleVa);
   }

   IndexedTriangle(JoltPhysicsObject container, long triangleVa) {
      super(container, triangleVa);
   }

   public void setMaterialIndex(int materialIndex) {
      long triangleVa = this.va();
      setMaterialIndex(triangleVa, materialIndex);
   }

   @Override
   public int getMaterialIndex() {
      long triangleVa = this.va();
      return getMaterialIndex(triangleVa);
   }

   private static native long createIndexedTriangle(int var0, int var1, int var2, int var3);

   private static native int getMaterialIndex(long var0);

   private static native void setMaterialIndex(long var0, int var2);
}
