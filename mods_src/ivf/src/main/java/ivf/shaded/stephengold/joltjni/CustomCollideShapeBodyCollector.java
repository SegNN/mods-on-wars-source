package ivf.shaded.stephengold.joltjni;

public abstract class CustomCollideShapeBodyCollector extends CollideShapeBodyCollector {
   public CustomCollideShapeBodyCollector() {
      long collectorVa = this.createCustomCollector();
      this.setVirtualAddressAsOwner(collectorVa);
   }

   public abstract void addHit(int var1);

   @Override
   public void reset() {
   }

   private native long createCustomCollector();
}
