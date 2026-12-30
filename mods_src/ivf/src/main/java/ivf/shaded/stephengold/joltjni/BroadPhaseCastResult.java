package ivf.shaded.stephengold.joltjni;

public class BroadPhaseCastResult extends JoltPhysicsObject {
   BroadPhaseCastResult() {
   }

   public BroadPhaseCastResult(JoltPhysicsObject container, long castResultVa) {
      super(container, castResultVa);
   }

   public int getBodyId() {
      long castResultVa = this.va();
      return getBodyId(castResultVa);
   }

   public RayCastBodyCollector getCollector() {
      JoltPhysicsObject container = this.getContainingObject();
      RayCastBodyCollector result;
      if (container instanceof RayCastBodyCollector) {
         result = (RayCastBodyCollector)container;
      } else {
         result = null;
      }

      return result;
   }

   public float getFraction() {
      long castResultVa = this.va();
      return getFraction(castResultVa);
   }

   final void setVirtualAddressAsOwner(long castResultVa) {
      Runnable freeingAction = () -> free(castResultVa);
      this.setVirtualAddress(castResultVa, freeingAction);
   }

   private static native void free(long var0);

   private static native int getBodyId(long var0);

   private static native float getFraction(long var0);
}
