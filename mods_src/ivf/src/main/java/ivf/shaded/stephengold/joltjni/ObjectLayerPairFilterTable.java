package ivf.shaded.stephengold.joltjni;

public class ObjectLayerPairFilterTable extends ObjectLayerPairFilter {
   public ObjectLayerPairFilterTable(int numObjectLayers) {
      long filterVa = create(numObjectLayers);
      this.setVirtualAddress(filterVa, () -> free(filterVa));
   }

   public ObjectLayerPairFilterTable disableCollision(int layer1, int layer2) {
      long filterVa = this.va();
      disableCollision(filterVa, layer1, layer2);
      return this;
   }

   public ObjectLayerPairFilterTable enableCollision(int layer1, int layer2) {
      long filterVa = this.va();
      enableCollision(filterVa, layer1, layer2);
      return this;
   }

   private static native long create(int var0);

   private static native void disableCollision(long var0, int var2, int var3);

   private static native void enableCollision(long var0, int var2, int var3);

   private static native void free(long var0);
}
