package ivf.shaded.stephengold.joltjni;

public class AllHitCollideShapeBodyCollector extends CollideShapeBodyCollector {
   public AllHitCollideShapeBodyCollector() {
      long collectorVa = createDefault();
      this.setVirtualAddressAsOwner(collectorVa);
   }

   public int countHits() {
      long collectorVa = this.va();
      return countHits(collectorVa);
   }

   public int get(int index) {
      long collectorVa = this.va();
      return getHit(collectorVa, index);
   }

   public int[] getHits() {
      long collectorVa = this.va();
      int numHits = countHits(collectorVa);
      int[] result = new int[numHits];

      for (int i = 0; i < numHits; i++) {
         int bodyId = getHit(collectorVa, i);
         result[i] = bodyId;
      }

      return result;
   }

   @Override
   public void reset() {
      long collectorVa = this.va();
      reset(collectorVa);
   }

   private static native int countHits(long var0);

   private static native long createDefault();

   private static native int getHit(long var0, int var2);

   private static native void reset(long var0);
}
