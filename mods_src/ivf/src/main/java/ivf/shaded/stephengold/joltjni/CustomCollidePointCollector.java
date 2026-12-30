package ivf.shaded.stephengold.joltjni;

public abstract class CustomCollidePointCollector extends CollidePointCollector {
   public CustomCollidePointCollector() {
      long collectorVa = this.createCustomCollector();
      this.setVirtualAddressAsOwner(collectorVa);
   }

   public abstract void addHit(long var1);

   @Override
   public void reset() {
   }

   private native long createCustomCollector();
}
