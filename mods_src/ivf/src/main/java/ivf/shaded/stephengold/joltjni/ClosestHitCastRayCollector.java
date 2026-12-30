package ivf.shaded.stephengold.joltjni;

public class ClosestHitCastRayCollector extends CastRayCollector {
   public ClosestHitCastRayCollector() {
      long collectorVa = createDefault();
      this.setVirtualAddressAsOwner(collectorVa);
   }

   public RayCastResult getHit() {
      long collectorVa = this.va();
      long hitVa = getHit(collectorVa);
      return new RayCastResult(this, hitVa);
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
