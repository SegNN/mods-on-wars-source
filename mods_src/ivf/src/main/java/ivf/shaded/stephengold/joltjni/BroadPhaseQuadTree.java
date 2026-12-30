package ivf.shaded.stephengold.joltjni;

public class BroadPhaseQuadTree extends BroadPhase {
   public BroadPhaseQuadTree() {
      long broadphaseVa = createDefault();
      this.setVirtualAddressAsOwner(broadphaseVa);
   }

   private static native long createDefault();
}
