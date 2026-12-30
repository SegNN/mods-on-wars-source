package ivf.shaded.stephengold.joltjni;

public class CapsuleShape extends ConvexShape {
   public CapsuleShape(float halfHeight, float radius) {
      long shapeVa = createCapsuleShape(halfHeight, radius);
      this.setVirtualAddressAsCoOwner(shapeVa);
   }

   CapsuleShape(long shapeVa) {
      this.setVirtualAddressAsCoOwner(shapeVa);
   }

   public float getHalfHeightOfCylinder() {
      long shapeVa = this.va();
      return getHalfHeightOfCylinder(shapeVa);
   }

   public float getRadius() {
      long shapeVa = this.va();
      return getRadius(shapeVa);
   }

   private static native long createCapsuleShape(float var0, float var1);

   private static native float getHalfHeightOfCylinder(long var0);

   private static native float getRadius(long var0);
}
