package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstSStrand;

public class SStrand extends RStrand implements ConstSStrand {
   public SStrand() {
      super(false);
      long strandVa = createDefault();
      this.setVirtualAddress(strandVa, () -> free(strandVa));
   }

   public SStrand(int startVertex, int endVertex, int materialIndex) {
      super(false);
      long strandVa = create(startVertex, endVertex, materialIndex);
      this.setVirtualAddress(strandVa, () -> free(strandVa));
   }

   SStrand(JoltPhysicsObject container, long strandVa) {
      super(container, strandVa);
   }

   @Override
   public int getMaterialIndex() {
      long strandVa = this.va();
      return getMaterialIndex(strandVa);
   }

   private static native long create(int var0, int var1, int var2);

   private static native long createDefault();

   private static native void free(long var0);

   private static native int getMaterialIndex(long var0);
}
