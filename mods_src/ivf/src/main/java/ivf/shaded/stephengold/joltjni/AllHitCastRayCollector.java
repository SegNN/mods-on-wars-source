package ivf.shaded.stephengold.joltjni;

import java.util.ArrayList;
import java.util.List;

public class AllHitCastRayCollector extends CastRayCollector {
   public AllHitCastRayCollector() {
      long collectorVa = createDefault();
      this.setVirtualAddressAsOwner(collectorVa);
   }

   public int countHits() {
      long collectorVa = this.va();
      return countHits(collectorVa);
   }

   public RayCastResult get(int index) {
      long collectorVa = this.va();
      long hitVa = getHit(collectorVa, index);
      return new RayCastResult(this, hitVa);
   }

   public List<RayCastResult> getHits() {
      long collectorVa = this.va();
      int numHits = countHits(collectorVa);
      List<RayCastResult> result = new ArrayList<>(numHits);

      for (int i = 0; i < numHits; i++) {
         long hitVa = getHit(collectorVa, i);
         result.add(new RayCastResult(this, hitVa));
      }

      return result;
   }

   public void sort() {
      long collectorVa = this.va();
      sort(collectorVa);
   }

   @Override
   public void reset() {
      long collectorVa = this.va();
      reset(collectorVa);
   }

   private static native int countHits(long var0);

   private static native long createDefault();

   private static native long getHit(long var0, int var2);

   private static native void reset(long var0);

   private static native void sort(long var0);
}
