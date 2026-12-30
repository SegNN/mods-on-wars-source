package ivf.shaded.stephengold.joltjni;

public abstract class CustomCastShapeBodyCollector extends CastShapeBodyCollector {
   public CustomCastShapeBodyCollector() {
      long collectorVa = this.createCustomCollector();
      this.setVirtualAddressAsOwner(collectorVa);
   }

   public abstract void addHit(long var1);

   @Override
   public void reset() {
   }

   private native long createCustomCollector();
}
