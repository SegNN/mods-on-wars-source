package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Array;

public final class SVertexList extends Array<SVertex> {
   public SVertexList() {
      long listVa = createDefault();
      this.setVirtualAddress(listVa, () -> free(listVa));
   }

   public SVertexList(SVertex... vertices) {
      this();

      for (SVertex vertex : vertices) {
         this.pushBack(vertex);
      }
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

   public SVertex get(int elementIndex) {
      long listVa = this.va();
      long vertexVa = getVertex(listVa, elementIndex);
      return new SVertex(this, vertexVa);
   }

   @Override
   public void resize(int numVertices) {
      long listVa = this.va();
      resize(listVa, numVertices);
   }

   public void set(int elementIndex, SVertex vertex) {
      long listVa = this.va();
      long vertexVa = vertex.va();
      setVertex(listVa, elementIndex, vertexVa);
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

   private static native long getVertex(long var0, int var2);

   private static native void resize(long var0, int var2);

   private static native void setVertex(long var0, int var2, long var3);

   private static native int size(long var0);
}
