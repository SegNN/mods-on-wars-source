package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EShapeSubType;
import ivf.shaded.stephengold.joltjni.readonly.ConstBoxShapeSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsMaterial;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class BoxShapeSettings extends ConvexShapeSettings implements ConstBoxShapeSettings {
   public BoxShapeSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Box);
   }

   public BoxShapeSettings(ConstBoxShapeSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EShapeSubType.Box);
   }

   public BoxShapeSettings(float radius) {
      this(radius, radius, radius);
   }

   public BoxShapeSettings(float xHalfExtent, float yHalfExtent, float zHalfExtent) {
      assert xHalfExtent > 0.0F : xHalfExtent;

      assert yHalfExtent > 0.0F : yHalfExtent;

      assert zHalfExtent > 0.0F : zHalfExtent;

      long materialVa = 0L;
      long settingsVa = createBoxShapeSettings(xHalfExtent, yHalfExtent, zHalfExtent, 0.05F, materialVa);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Box);
   }

   public BoxShapeSettings(float xHalfExtent, float yHalfExtent, float zHalfExtent, float convexRadius) {
      this(xHalfExtent, yHalfExtent, zHalfExtent, convexRadius, null);
   }

   public BoxShapeSettings(float xHalfExtent, float yHalfExtent, float zHalfExtent, float convexRadius, ConstPhysicsMaterial material) {
      long materialVa = material == null ? 0L : material.targetVaOrZero();
      long settingsVa = createBoxShapeSettings(xHalfExtent, yHalfExtent, zHalfExtent, convexRadius, materialVa);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Box);
   }

   BoxShapeSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Box);
   }

   public BoxShapeSettings(Vec3Arg halfExtents) {
      this(halfExtents, 0.05F);
   }

   public BoxShapeSettings(Vec3Arg halfExtents, float convexRadius) {
      this(halfExtents, convexRadius, null);
   }

   public BoxShapeSettings(Vec3Arg halfExtents, float convexRadius, ConstPhysicsMaterial material) {
      float hx = halfExtents.getX();
      float hy = halfExtents.getY();
      float hz = halfExtents.getZ();
      long materialVa = material == null ? 0L : material.targetVaOrZero();
      long settingsVa = createBoxShapeSettings(hx, hy, hz, convexRadius, materialVa);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Box);
   }

   public void set(ConstBoxShapeSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setConvexRadius(float radius) {
      long settingsVa = this.va();
      setConvexRadius(settingsVa, radius);
   }

   public void setHalfExtent(float hx, float hy, float hz) {
      long settingsVa = this.va();
      setHalfExtent(settingsVa, hx, hy, hz);
   }

   public void setHalfExtent(Vec3Arg halfExtents) {
      long settingsVa = this.va();
      float hx = halfExtents.getX();
      float hy = halfExtents.getY();
      float hz = halfExtents.getZ();
      setHalfExtent(settingsVa, hx, hy, hz);
   }

   @Override
   public float getConvexRadius() {
      long settingsVa = this.va();
      return getConvexRadius(settingsVa);
   }

   @Override
   public Vec3 getHalfExtent() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getHalfExtent(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getHalfExtent(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getHalfExtent(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   private static native void assign(long var0, long var2);

   private static native long createBoxShapeSettings(float var0, float var1, float var2, float var3, long var4);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native float getConvexRadius(long var0);

   private static native void getHalfExtent(long var0, FloatBuffer var2);

   private static native void setConvexRadius(long var0, float var2);

   private static native void setHalfExtent(long var0, float var2, float var3, float var4);
}
