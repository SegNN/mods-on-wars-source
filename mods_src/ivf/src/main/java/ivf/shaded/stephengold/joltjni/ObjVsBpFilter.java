package ivf.shaded.stephengold.joltjni;

public class ObjVsBpFilter extends ObjectVsBroadPhaseLayerFilter {
   public ObjVsBpFilter(int numObjectLayers, int numBpLayers) {
      long filterVa = createObjVsBpFilter(numObjectLayers, numBpLayers);
      this.setVirtualAddress(filterVa, () -> free(filterVa));
   }

   public ObjVsBpFilter disableBp(int bpLayer) {
      long filterVa = this.va();
      disableBp(filterVa, bpLayer);
      return this;
   }

   public ObjVsBpFilter disableObj(int objLayer) {
      long filterVa = this.va();
      disableObj(filterVa, objLayer);
      return this;
   }

   public ObjVsBpFilter disablePair(int objLayer, int bpLayer) {
      long filterVa = this.va();
      disablePair(filterVa, objLayer, bpLayer);
      return this;
   }

   private static native long createObjVsBpFilter(int var0, int var1);

   private static native void disableBp(long var0, int var2);

   private static native void disableObj(long var0, int var2);

   private static native void disablePair(long var0, int var2, int var3);

   private static native void free(long var0);
}
