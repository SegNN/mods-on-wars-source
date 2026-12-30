package ivf.shaded.stephengold.joltjni;

public final class SupportBuffer extends JoltPhysicsObject {
   public SupportBuffer() {
      long bufferVa = createDefault();
      this.setVirtualAddress(bufferVa, () -> free(bufferVa));
   }

   private static native long createDefault();

   private static native void free(long var0);
}
