package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstObjectLayerPairFilter;

public class DefaultObjectLayerFilter extends ObjectLayerFilter {
   DefaultObjectLayerFilter(ConstObjectLayerPairFilter pairFilter, int objectLayer) {
      super(true);
      long pairFilterVa = pairFilter.targetVa();
      long filterVa = createFromPairFilter(pairFilterVa, objectLayer);
      this.setVirtualAddressAsOwner(filterVa);
   }

   private static native long createFromPairFilter(long var0, int var2);
}
