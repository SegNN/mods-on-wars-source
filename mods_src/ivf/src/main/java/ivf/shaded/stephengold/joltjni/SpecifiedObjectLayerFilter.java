package ivf.shaded.stephengold.joltjni;

public class SpecifiedObjectLayerFilter extends ObjectLayerFilter {
   public SpecifiedObjectLayerFilter(int layerIndex) {
      super(true);
      long filterVa = createSpecifiedObjectLayerFilter(layerIndex);
      this.setVirtualAddressAsOwner(filterVa);
   }

   private static native long createSpecifiedObjectLayerFilter(int var0);
}
