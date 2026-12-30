package ivf.shaded.stephengold.joltjni;

public class ObjVsObjFilter extends ObjectLayerPairFilter {
   public ObjVsObjFilter(int numObjectLayers) {
      long filterVa = createObjVsObjFilter(numObjectLayers);
      this.setVirtualAddress(filterVa, () -> free(filterVa));
   }

   public ObjVsObjFilter disableLayer(int layer) {
      long filterVa = this.va();
      disableLayer(filterVa, layer);
      return this;
   }

   public ObjVsObjFilter disablePair(int layer1, int layer2) {
      long filterVa = this.va();
      disablePair(filterVa, layer1, layer2);
      return this;
   }

   private static native long createObjVsObjFilter(int var0);

   private static native void disableLayer(long var0, int var2);

   private static native void disablePair(long var0, int var2, int var3);

   private static native void free(long var0);
}
