package ivf.shaded.stephengold.joltjni;

public class CylinderShape extends ConvexShape {
   public CylinderShape(float halfHeight, float radius) {
      this(halfHeight, radius, 0.05F);
   }

   public CylinderShape(float halfHeight, float radius, float convexRadius) {
      long shapeVa = createCylinderShape(halfHeight, radius, convexRadius);
      this.setVirtualAddressAsCoOwner(shapeVa);
   }

   CylinderShape(long shapeVa) {
      this.setVirtualAddressAsCoOwner(shapeVa);
   }

   public float getConvexRadius() {
      long shapeVa = this.va();
      return getConvexRadius(shapeVa);
   }

   public float getHalfHeight() {
      long shapeVa = this.va();
      return getHalfHeight(shapeVa);
   }

   public float getRadius() {
      long shapeVa = this.va();
      return getRadius(shapeVa);
   }

   private static native long createCylinderShape(float var0, float var1, float var2);

   private static native float getConvexRadius(long var0);

   private static native float getHalfHeight(long var0);

   private static native float getRadius(long var0);
}
