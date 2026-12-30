package ivf.shaded.stephengold.joltjni;

public class TaperedCylinderShape extends ConvexShape {
   TaperedCylinderShape(long shapeVa) {
      this.setVirtualAddressAsCoOwner(shapeVa);
   }

   public float getBottomRadius() {
      long shapeVa = this.va();
      return getBottomRadius(shapeVa);
   }

   public float getConvexRadius() {
      long shapeVa = this.va();
      return getConvexRadius(shapeVa);
   }

   public float getHalfHeight() {
      long shapeVa = this.va();
      return getHalfHeight(shapeVa);
   }

   public float getTopRadius() {
      long shapeVa = this.va();
      return getTopRadius(shapeVa);
   }

   private static native float getBottomRadius(long var0);

   private static native float getConvexRadius(long var0);

   private static native float getHalfHeight(long var0);

   private static native float getTopRadius(long var0);
}
