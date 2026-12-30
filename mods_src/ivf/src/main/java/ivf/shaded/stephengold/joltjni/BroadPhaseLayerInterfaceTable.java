package ivf.shaded.stephengold.joltjni;

public class BroadPhaseLayerInterfaceTable extends BroadPhaseLayerInterface {
   public BroadPhaseLayerInterfaceTable(int numObjLayers, int numBpLayers) {
      long mapVa = createDefault(numObjLayers, numBpLayers);
      this.setVirtualAddress(mapVa, () -> free(mapVa));
   }

   public BroadPhaseLayerInterfaceTable mapObjectToBroadPhaseLayer(int objLayer, int bpLayer) {
      long mapVa = this.va();
      mapObjectToBroadPhaseLayer(mapVa, objLayer, bpLayer);
      return this;
   }

   private static native long createDefault(int var0, int var1);

   private static native void free(long var0);

   private static native void mapObjectToBroadPhaseLayer(long var0, int var2, int var3);
}
