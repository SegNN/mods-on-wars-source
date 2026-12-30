package ivf.shaded.stephengold.joltjni;

public abstract class CollideShapeCollector extends JoltPhysicsObject {
   CollideShapeCollector() {
   }

   public abstract void reset();

   final void setVirtualAddressAsOwner(long collectorVa) {
      Runnable freeingAction = () -> free(collectorVa);
      this.setVirtualAddress(collectorVa, freeingAction);
   }

   private static native void free(long var0);
}
