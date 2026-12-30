package ivf.shaded.stephengold.joltjni;

public class ClosestHitCollideShapeCollector extends CollideShapeCollector {
   public ClosestHitCollideShapeCollector() {
      long collectorVa = createDefault();
      this.setVirtualAddressAsOwner(collectorVa);
   }

   public CollideShapeResult getHit() {
      long collectorVa = this.va();
      long hitVa = getHit(collectorVa);
      return new CollideShapeResult(this, hitVa);
   }

   public boolean hadHit() {
      long collectorVa = this.va();
      return hadHit(collectorVa);
   }

   @Override
   public void reset() {
      long collectorVa = this.va();
      reset(collectorVa);
   }

   private static native long createDefault();

   private static native long getHit(long var0);

   private static native boolean hadHit(long var0);

   private static native void reset(long var0);
}
