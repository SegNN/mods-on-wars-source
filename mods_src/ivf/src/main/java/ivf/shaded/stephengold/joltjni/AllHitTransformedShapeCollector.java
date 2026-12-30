package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstTransformedShape;
import java.util.ArrayList;
import java.util.List;

public class AllHitTransformedShapeCollector extends TransformedShapeCollector {
   public AllHitTransformedShapeCollector() {
      long collectorVa = createDefault();
      this.setVirtualAddressAsOwner(collectorVa);
   }

   public int countHits() {
      long collectorVa = this.va();
      return countHits(collectorVa);
   }

   public ConstTransformedShape get(int index) {
      long collectorVa = this.va();
      long hitVa = getHit(collectorVa, index);
      ConstTransformedShape result = new TransformedShape(hitVa, true);
      return result;
   }

   public List<ConstTransformedShape> getHits() {
      long collectorVa = this.va();
      int numHits = countHits(collectorVa);
      List<ConstTransformedShape> result = new ArrayList<>(numHits);

      for (int i = 0; i < numHits; i++) {
         long hitVa = getHit(collectorVa, i);
         ConstTransformedShape hit = new TransformedShape(hitVa, true);
         result.add(hit);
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

   private static native long getHit(long var0, int var2);

   private static native void reset(long var0);
}
