package ivf.shaded.stephengold.joltjni;

public abstract class CastShapeCollector extends JoltPhysicsObject {
   CastShapeCollector() {
   }

   public abstract void reset();

   final void setVirtualAddressAsOwner(long collectorVa) {
      Runnable freeingAction = () -> free(collectorVa);
      this.setVirtualAddress(collectorVa, freeingAction);
   }

   private static native void free(long var0);
}
