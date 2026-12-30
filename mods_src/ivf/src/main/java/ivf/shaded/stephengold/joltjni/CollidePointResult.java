package ivf.shaded.stephengold.joltjni;

public class CollidePointResult extends JoltPhysicsObject {
   CollidePointResult(JoltPhysicsObject container, long pointResultVa) {
      super(container, pointResultVa);
   }

   public CollidePointResult(long pointResultVa) {
      this.setVirtualAddress(pointResultVa);
   }

   public int getBodyId() {
      long pointResultVa = this.va();
      return getBodyId(pointResultVa);
   }

   public int getSubShapeId2() {
      long pointResultVa = this.va();
      return getSubShapeId2(pointResultVa);
   }

   private static native int getBodyId(long var0);

   private static native int getSubShapeId2(long var0);
}
