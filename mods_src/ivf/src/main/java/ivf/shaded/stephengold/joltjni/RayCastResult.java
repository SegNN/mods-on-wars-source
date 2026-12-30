package ivf.shaded.stephengold.joltjni;

public class RayCastResult extends BroadPhaseCastResult {
   public RayCastResult() {
      long castResultVa = createRayCastResult();
      this.setVirtualAddressAsOwner(castResultVa);
   }

   public RayCastResult(JoltPhysicsObject underlying, long castResultVa) {
      super(underlying, castResultVa);
   }

   public int getSubShapeId2() {
      long castResultVa = this.va();
      return getSubShapeId2(castResultVa);
   }

   private static native long createRayCastResult();

   private static native int getSubShapeId2(long var0);
}
