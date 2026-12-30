package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;

public class TriangleShape extends ConvexShape {
   public TriangleShape(float v1x, float v1y, float v1z, float v2x, float v2y, float v2z, float v3x, float v3y, float v3z, float convexRadius) {
      long shapeVa = createTriangleShape(v1x, v1y, v1z, v2x, v2y, v2z, v3x, v3y, v3z, convexRadius);
      this.setVirtualAddressAsCoOwner(shapeVa);
   }

   TriangleShape(long shapeVa) {
      this.setVirtualAddressAsCoOwner(shapeVa);
   }

   public TriangleShape(Vec3Arg v1, Vec3Arg v2, Vec3Arg v3) {
      this(v1, v2, v3, 0.0F);
   }

   public TriangleShape(Vec3Arg v1, Vec3Arg v2, Vec3Arg v3, float convexRadius) {
      float v1x = v1.getX();
      float v1y = v1.getY();
      float v1z = v1.getZ();
      float v2x = v2.getX();
      float v2y = v2.getY();
      float v2z = v2.getZ();
      float v3x = v3.getX();
      float v3y = v3.getY();
      float v3z = v3.getZ();
      long shapeVa = createTriangleShape(v1x, v1y, v1z, v2x, v2y, v2z, v3x, v3y, v3z, convexRadius);
      this.setVirtualAddressAsCoOwner(shapeVa);
   }

   public float getConvexRadius() {
      long shapeVa = this.va();
      return getConvexRadius(shapeVa);
   }

   private static native long createTriangleShape(
      float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9
   );

   private static native float getConvexRadius(long var0);
}
