package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstRStrand;

public class RStrand extends JoltPhysicsObject implements ConstRStrand {
   public RStrand() {
      long strandVa = createDefault();
      this.setVirtualAddress(strandVa, () -> free(strandVa));
   }

   RStrand(boolean dummy) {
   }

   public RStrand(int startVertex, int endVertex) {
      long strandVa = create(startVertex, endVertex);
      this.setVirtualAddress(strandVa, () -> free(strandVa));
   }

   RStrand(JoltPhysicsObject container, long strandVa) {
      super(container, strandVa);
   }

   @Override
   public int getEndVtx() {
      long strandVa = this.va();
      return getEndVtx(strandVa);
   }

   @Override
   public int getStartVtx() {
      long strandVa = this.va();
      return getStartVtx(strandVa);
   }

   @Override
   public int vertexCount() {
      long strandVa = this.va();
      return vertexCount(strandVa);
   }

   private static native long create(int var0, int var1);

   private static native long createDefault();

   private static native void free(long var0);

   private static native int getEndVtx(long var0);

   private static native int getStartVtx(long var0);

   private static native int vertexCount(long var0);
}
