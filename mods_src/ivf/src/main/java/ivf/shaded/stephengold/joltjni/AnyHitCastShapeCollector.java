package ivf.shaded.stephengold.joltjni;

public class AnyHitCastShapeCollector extends CastShapeCollector {
   public AnyHitCastShapeCollector() {
      long collectorVa = createDefault();
      this.setVirtualAddressAsOwner(collectorVa);
   }

   public ShapeCastResult getHit() {
      long collectorVa = this.va();
      long resultVa = getHit(collectorVa);
      return new ShapeCastResult(this, resultVa);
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
