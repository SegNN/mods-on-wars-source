package ivf.shaded.stephengold.joltjni;

public abstract class RayCastBodyCollector extends JoltPhysicsObject {
   RayCastBodyCollector() {
   }

   public abstract void reset();

   protected void forceEarlyOut() {
      long collectorVa = this.va();
      forceEarlyOut(collectorVa);
   }

   final void setVirtualAddressAsOwner(long collectorVa) {
      Runnable freeingAction = () -> free(collectorVa);
      this.setVirtualAddress(collectorVa, freeingAction);
   }

   private static native void forceEarlyOut(long var0);

   private static native void free(long var0);
}
