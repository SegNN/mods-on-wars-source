package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Array;

public final class IndexedTriangleList extends Array<IndexedTriangle> {
   public IndexedTriangleList() {
      long listVa = createDefault();
      this.setVirtualAddress(listVa, () -> free(listVa));
   }

   @Override
   public int capacity() {
      long listVa = this.va();
      return capacity(listVa);
   }

   @Override
   public void erase(int startIndex, int stopIndex) {
      long listVa = this.va();
      erase(listVa, startIndex, stopIndex);
   }

   public IndexedTriangle get(int elementIndex) {
      long listVa = this.va();
      long triangleVa = getTriangle(listVa, elementIndex);
      return new IndexedTriangle(this, triangleVa);
   }

   @Override
   public void resize(int numTriangles) {
      long listVa = this.va();
      resize(listVa, numTriangles);
   }

   public void set(int elementIndex, IndexedTriangle triangle) {
      long listVa = this.va();
      long triangleVa = triangle.va();
      setTriangle(listVa, elementIndex, triangleVa);
   }

   @Override
   public int size() {
      long listVa = this.va();
      return size(listVa);
   }

   private static native int capacity(long var0);

   private static native long createDefault();

   private static native void erase(long var0, int var2, int var3);

   private static native void free(long var0);

   private static native long getTriangle(long var0, int var2);

   private static native void resize(long var0, int var2);

   private static native void setTriangle(long var0, int var2, long var3);

   private static native int size(long var0);
}
