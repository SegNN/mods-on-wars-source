package ivf.shaded.stephengold.joltjni;

public class SphereShape extends ConvexShape {
   public SphereShape(float radius) {
      long shapeVa = createSphereShape(radius);
      this.setVirtualAddressAsCoOwner(shapeVa);
   }

   SphereShape(long shapeVa) {
      this.setVirtualAddressAsCoOwner(shapeVa);
   }

   public float getRadius() {
      long shapeVa = this.va();
      return getRadius(shapeVa);
   }

   private static native long createSphereShape(float var0);

   private static native float getRadius(long var0);
}
