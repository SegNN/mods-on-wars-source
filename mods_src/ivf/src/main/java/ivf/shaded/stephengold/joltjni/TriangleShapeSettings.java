package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EShapeSubType;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class TriangleShapeSettings extends ConvexShapeSettings {
   public TriangleShapeSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Triangle);
   }

   public TriangleShapeSettings(
      float v1x, float v1y, float v1z, float v2x, float v2y, float v2z, float v3x, float v3y, float v3z, float convexRadius, PhysicsMaterial material
   ) {
      long materialVa = material == null ? 0L : material.va();
      long settingsVa = createTriangleShapeSettings(v1x, v1y, v1z, v2x, v2y, v2z, v3x, v3y, v3z, convexRadius, materialVa);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Triangle);
   }

   TriangleShapeSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Triangle);
   }

   public TriangleShapeSettings(TriangleShapeSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EShapeSubType.Triangle);
   }

   public TriangleShapeSettings(Vec3Arg v1, Vec3Arg v2, Vec3Arg v3) {
      this(v1, v2, v3, 0.0F);
   }

   public TriangleShapeSettings(Vec3Arg v1, Vec3Arg v2, Vec3Arg v3, float convexRadius) {
      this(v1, v2, v3, convexRadius, null);
   }

   public TriangleShapeSettings(Vec3Arg v1, Vec3Arg v2, Vec3Arg v3, float convexRadius, PhysicsMaterial material) {
      float v1x = v1.getX();
      float v1y = v1.getY();
      float v1z = v1.getZ();
      float v2x = v2.getX();
      float v2y = v2.getY();
      float v2z = v2.getZ();
      float v3x = v3.getX();
      float v3y = v3.getY();
      float v3z = v3.getZ();
      long materialVa = material == null ? 0L : material.va();
      long settingsVa = createTriangleShapeSettings(v1x, v1y, v1z, v2x, v2y, v2z, v3x, v3y, v3z, convexRadius, materialVa);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Triangle);
   }

   public float getConvexRadius() {
      long settingsVa = this.va();
      return getConvexRadius(settingsVa);
   }

   public Vec3 getV1() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getV1(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public Vec3 getV2() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getV2(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public Vec3 getV3() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getV3(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void set(TriangleShapeSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public void setConvexRadius(float radius) {
      long settingsVa = this.va();
      setConvexRadius(settingsVa, radius);
   }

   public void setV1(float x, float y, float z) {
      long settingsVa = this.va();
      setV1(settingsVa, x, y, z);
   }

   public void setV2(float x, float y, float z) {
      long settingsVa = this.va();
      setV2(settingsVa, x, y, z);
   }

   public void setV3(float x, float y, float z) {
      long settingsVa = this.va();
      setV3(settingsVa, x, y, z);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native long createTriangleShapeSettings(
      float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, long var10
   );

   private static native float getConvexRadius(long var0);

   private static native void getV1(long var0, FloatBuffer var2);

   private static native void getV2(long var0, FloatBuffer var2);

   private static native void getV3(long var0, FloatBuffer var2);

   private static native void setConvexRadius(long var0, float var2);

   private static native void setV1(long var0, float var2, float var3, float var4);

   private static native void setV2(long var0, float var2, float var3, float var4);

   private static native void setV3(long var0, float var2, float var3, float var4);
}
