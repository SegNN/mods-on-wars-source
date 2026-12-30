package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstEdge;

public class Edge extends JoltPhysicsObject implements ConstEdge {
   public Edge() {
      long edgeVa = createDefault();
      this.setVirtualAddress(edgeVa, () -> free(edgeVa));
   }

   public Edge(ConstEdge original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   Edge(JoltPhysicsObject container, long edgeVa) {
      super(container, edgeVa);
   }

   public void set(ConstEdge source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public Edge setCompliance(float compliance) {
      long edgeVa = this.va();
      setCompliance(edgeVa, compliance);
      return this;
   }

   public Edge setRestLength(float length) {
      long edgeVa = this.va();
      setRestLength(edgeVa, length);
      return this;
   }

   public Edge setVertex(int indexInEdge, int indexInMesh) {
      assert indexInEdge >= 0 && indexInEdge < 2 : "indexInEdge = " + indexInEdge;

      long edgeVa = this.va();
      setVertex(edgeVa, indexInEdge, indexInMesh);
      return this;
   }

   @Override
   public float getCompliance() {
      long edgeVa = this.va();
      return getCompliance(edgeVa);
   }

   @Override
   public float getRestLength() {
      long edgeVa = this.va();
      return getRestLength(edgeVa);
   }

   @Override
   public int getVertex(int indexInEdge) {
      assert indexInEdge >= 0 && indexInEdge < 2 : "indexInEdge = " + indexInEdge;

      long edgeVa = this.va();
      return getVertex(edgeVa, indexInEdge);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native float getCompliance(long var0);

   private static native float getRestLength(long var0);

   private static native int getVertex(long var0, int var2);

   private static native void setCompliance(long var0, float var2);

   private static native void setRestLength(long var0, float var2);

   private static native void setVertex(long var0, int var2, int var3);
}
