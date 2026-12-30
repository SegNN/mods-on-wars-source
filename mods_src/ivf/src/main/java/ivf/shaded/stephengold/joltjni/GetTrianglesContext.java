package ivf.shaded.stephengold.joltjni;

public class GetTrianglesContext extends JoltPhysicsObject {
   public GetTrianglesContext() {
      long contextVa = createDefault();
      this.setVirtualAddress(contextVa, () -> free(contextVa));
   }

   private static native long createDefault();

   private static native void free(long var0);
}
