package ivf.shaded.stephengold.joltjni;

public class SpecifiedBroadPhaseLayerFilter extends BroadPhaseLayerFilter {
   public SpecifiedBroadPhaseLayerFilter(int layerIndex) {
      super(true);
      long filterVa = createSpecifiedBroadPhaseLayerFilter(layerIndex);
      this.setVirtualAddressAsOwner(filterVa);
   }

   private static native long createSpecifiedBroadPhaseLayerFilter(int var0);
}
