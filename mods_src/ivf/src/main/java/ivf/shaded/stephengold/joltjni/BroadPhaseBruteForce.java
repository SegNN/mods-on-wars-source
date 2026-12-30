package ivf.shaded.stephengold.joltjni;

public class BroadPhaseBruteForce extends BroadPhase {
   public BroadPhaseBruteForce() {
      long broadphaseVa = createDefault();
      this.setVirtualAddressAsOwner(broadphaseVa);
   }

   private static native long createDefault();
}
