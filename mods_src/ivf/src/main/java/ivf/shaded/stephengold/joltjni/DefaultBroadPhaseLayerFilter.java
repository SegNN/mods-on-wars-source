package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstObjectVsBroadPhaseLayerFilter;

public class DefaultBroadPhaseLayerFilter extends BroadPhaseLayerFilter {
   DefaultBroadPhaseLayerFilter(ConstObjectVsBroadPhaseLayerFilter pairFilter, int objectLayer) {
      super(true);
      long pairFilterVa = pairFilter.targetVa();
      long filterVa = createFromPairFilter(pairFilterVa, objectLayer);
      this.setVirtualAddressAsOwner(filterVa);
   }

   private static native long createFromPairFilter(long var0, int var2);
}
