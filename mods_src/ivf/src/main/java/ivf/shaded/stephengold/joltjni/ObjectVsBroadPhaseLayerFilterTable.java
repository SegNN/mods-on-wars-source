package ivf.shaded.stephengold.joltjni;

public class ObjectVsBroadPhaseLayerFilterTable extends ObjectVsBroadPhaseLayerFilter {
   public ObjectVsBroadPhaseLayerFilterTable(BroadPhaseLayerInterface bplInterface, int numBpLayers, ObjectLayerPairFilter olPairFilter, int numObjLayers) {
      long bpliVa = bplInterface.va();
      long olpfVa = olPairFilter.va();
      long mapVa = create(bpliVa, numBpLayers, olpfVa, numObjLayers);
      this.setVirtualAddress(mapVa, () -> free(mapVa));
   }

   private static native long create(long var0, int var2, long var3, int var5);

   private static native void free(long var0);
}
