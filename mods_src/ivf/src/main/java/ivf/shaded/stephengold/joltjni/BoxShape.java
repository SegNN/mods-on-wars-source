package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsMaterial;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class BoxShape extends ConvexShape {
   public BoxShape(double xHalfExtent, double yHalfExtent, double zHalfExtent) {
      this((float)xHalfExtent, (float)yHalfExtent, (float)zHalfExtent);
   }

   public BoxShape(float halfExtent) {
      this(halfExtent, halfExtent, halfExtent);
   }

   public BoxShape(float xHalfExtent, float yHalfExtent, float zHalfExtent) {
      assert xHalfExtent > 0.0F : xHalfExtent;

      assert yHalfExtent > 0.0F : yHalfExtent;

      assert zHalfExtent > 0.0F : zHalfExtent;

      long materialVa = 0L;
      long shapeVa = createBoxShape(xHalfExtent, yHalfExtent, zHalfExtent, 0.05F, materialVa);
      this.setVirtualAddressAsCoOwner(shapeVa);
   }

   public BoxShape(float xHalfExtent, float yHalfExtent, float zHalfExtent, float convexRadius) {
      this(xHalfExtent, yHalfExtent, zHalfExtent, convexRadius, null);
   }

   public BoxShape(float xHalfExtent, float yHalfExtent, float zHalfExtent, float convexRadius, ConstPhysicsMaterial material) {
      assert xHalfExtent > 0.0F : xHalfExtent;

      assert yHalfExtent > 0.0F : yHalfExtent;

      assert zHalfExtent > 0.0F : zHalfExtent;

      long materialVa = material == null ? 0L : material.targetVaOrZero();
      long shapeVa = createBoxShape(xHalfExtent, yHalfExtent, zHalfExtent, convexRadius, materialVa);
      this.setVirtualAddressAsCoOwner(shapeVa);
   }

   BoxShape(long shapeVa) {
      this.setVirtualAddressAsCoOwner(shapeVa);
   }

   public BoxShape(Vec3Arg halfExtents) {
      this(halfExtents, 0.05F);
   }

   public BoxShape(Vec3Arg halfExtents, float convexRadius) {
      this(halfExtents, convexRadius, null);
   }

   public BoxShape(Vec3Arg halfExtents, float convexRadius, ConstPhysicsMaterial material) {
      float xHalfExtent = halfExtents.getX();
      float yHalfExtent = halfExtents.getY();
      float zHalfExtent = halfExtents.getZ();

      assert xHalfExtent > 0.0F : xHalfExtent;

      assert yHalfExtent > 0.0F : yHalfExtent;

      assert zHalfExtent > 0.0F : zHalfExtent;

      long materialVa = material == null ? 0L : material.targetVaOrZero();
      long shapeVa = createBoxShape(xHalfExtent, yHalfExtent, zHalfExtent, convexRadius, materialVa);
      this.setVirtualAddressAsCoOwner(shapeVa);
   }

   public float getConvexRadius() {
      long shapeVa = this.va();
      return getConvexRadius(shapeVa);
   }

   public Vec3 getHalfExtent() {
      long shapeVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getHalfExtent(shapeVa, storeFloats);
      return new Vec3(storeFloats);
   }

   private static native long createBoxShape(float var0, float var1, float var2, float var3, long var4);

   private static native float getConvexRadius(long var0);

   private static native void getHalfExtent(long var0, FloatBuffer var2);
}
