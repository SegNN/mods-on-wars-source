package ivf.shaded.stephengold.joltjni;

public class SupportingFace extends VertexArray {
   public SupportingFace() {
      super(32);
      long faceVa = createDefault();
      this.setVirtualAddress(faceVa, () -> free(faceVa));
   }

   private static native long createDefault();

   private static native void free(long var0);
}
