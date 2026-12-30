package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EShapeSubType;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class HeightFieldShapeSettings extends ShapeSettings {
   public HeightFieldShapeSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.HeightField);
   }

   public HeightFieldShapeSettings(
      float[] samples,
      float offsetX,
      float offsetY,
      float offsetZ,
      float scaleX,
      float scaleY,
      float scaleZ,
      int sampleCount,
      byte[] materialIndices,
      PhysicsMaterialList materialList
   ) {
      long listVa = materialList.va();
      long settingsVa = createSettingsFromArray(samples, offsetX, offsetY, offsetZ, scaleX, scaleY, scaleZ, sampleCount, materialIndices, listVa);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.HeightField);
   }

   public HeightFieldShapeSettings(float[] samples, Vec3Arg offset, Vec3Arg scale, int sampleCount) {
      this(samples, offset, scale, sampleCount, null);
   }

   public HeightFieldShapeSettings(float[] samples, Vec3Arg offset, Vec3Arg scale, int sampleCount, byte[] materialIndices) {
      this(samples, offset, scale, sampleCount, materialIndices, new PhysicsMaterialList());
   }

   public HeightFieldShapeSettings(float[] samples, Vec3Arg offset, Vec3Arg scale, int sampleCount, byte[] materialIndices, PhysicsMaterialList materialList) {
      float offsetX = offset.getX();
      float offsetY = offset.getY();
      float offsetZ = offset.getZ();
      float scaleX = scale.getX();
      float scaleY = scale.getY();
      float scaleZ = scale.getZ();
      long listVa = materialList.va();
      long settingsVa = createSettingsFromArray(samples, offsetX, offsetY, offsetZ, scaleX, scaleY, scaleZ, sampleCount, materialIndices, listVa);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.HeightField);
   }

   public HeightFieldShapeSettings(FloatBuffer samples, float offsetX, float offsetY, float offsetZ, float scaleX, float scaleY, float scaleZ, int sampleCount) {
      long settingsVa = createFromBufferNoMats(samples, offsetX, offsetY, offsetZ, scaleX, scaleY, scaleZ, sampleCount);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.HeightField);
   }

   public HeightFieldShapeSettings(
      FloatBuffer samples,
      float offsetX,
      float offsetY,
      float offsetZ,
      float scaleX,
      float scaleY,
      float scaleZ,
      int sampleCount,
      byte[] materialIndices,
      PhysicsMaterialList materialList
   ) {
      long listVa = materialList.va();
      long settingsVa = createSettingsFromBuffer(samples, offsetX, offsetY, offsetZ, scaleX, scaleY, scaleZ, sampleCount, materialIndices, listVa);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.HeightField);
   }

   public HeightFieldShapeSettings(FloatBuffer samples, Vec3Arg offset, Vec3Arg scale, int sampleCount) {
      float offsetX = offset.getX();
      float offsetY = offset.getY();
      float offsetZ = offset.getZ();
      float scaleX = scale.getX();
      float scaleY = scale.getY();
      float scaleZ = scale.getZ();
      long settingsVa = createFromBufferNoMats(samples, offsetX, offsetY, offsetZ, scaleX, scaleY, scaleZ, sampleCount);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.HeightField);
   }

   public HeightFieldShapeSettings(FloatBuffer samples, Vec3Arg offset, Vec3Arg scale, int sampleCount, byte[] materialIndices) {
      this(samples, offset, scale, sampleCount, materialIndices, new PhysicsMaterialList());
   }

   public HeightFieldShapeSettings(
      FloatBuffer samples, Vec3Arg offset, Vec3Arg scale, int sampleCount, byte[] materialIndices, PhysicsMaterialList materialList
   ) {
      float offsetX = offset.getX();
      float offsetY = offset.getY();
      float offsetZ = offset.getZ();
      float scaleX = scale.getX();
      float scaleY = scale.getY();
      float scaleZ = scale.getZ();
      long listVa = materialList.va();
      long settingsVa = createSettingsFromBuffer(samples, offsetX, offsetY, offsetZ, scaleX, scaleY, scaleZ, sampleCount, materialIndices, listVa);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.HeightField);
   }

   public HeightFieldShapeSettings(HeightFieldShapeSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EShapeSubType.HeightField);
   }

   HeightFieldShapeSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.HeightField);
   }

   public float getActiveEdgeCosThresholdAngle() {
      long settingsVa = this.va();
      return getActiveEdgeCosThresholdAngle(settingsVa);
   }

   public int getBitsPerSample() {
      long settingsVa = this.va();
      return getBitsPerSample(settingsVa);
   }

   public int getBlockSize() {
      long settingsVa = this.va();
      return getBlockSize(settingsVa);
   }

   public float getMaxHeightValue() {
      long settingsVa = this.va();
      return getMaxHeightValue(settingsVa);
   }

   public float getMinHeightValue() {
      long settingsVa = this.va();
      return getMinHeightValue(settingsVa);
   }

   public Vec3 getOffset() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getOffset(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public int getSampleCount() {
      long settingsVa = this.va();
      return getSampleCount(settingsVa);
   }

   public Vec3 getScale() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getScale(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void set(HeightFieldShapeSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public void setActiveEdgeCosThresholdAngle(float cosine) {
      long settingsVa = this.va();
      setActiveEdgeCosThresholdAngle(settingsVa, cosine);
   }

   public void setBitsPerSample(int numBits) {
      long settingsVa = this.va();
      setBitsPerSample(settingsVa, numBits);
   }

   public void setBlockSize(int numRows) {
      long settingsVa = this.va();
      setBlockSize(settingsVa, numRows);
   }

   public void setMaxHeightValue(float maxHeight) {
      long settingsVa = this.va();
      setMaxHeightValue(settingsVa, maxHeight);
   }

   public void setMinHeightValue(float minHeight) {
      long settingsVa = this.va();
      setMinHeightValue(settingsVa, minHeight);
   }

   public void setOffset(Vec3Arg offset) {
      long settingsVa = this.va();
      float dx = offset.getX();
      float dy = offset.getY();
      float dz = offset.getZ();
      setOffset(settingsVa, dx, dy, dz);
   }

   public void setScale(Vec3Arg scale) {
      long settingsVa = this.va();
      float sx = scale.getX();
      float sy = scale.getY();
      float sz = scale.getZ();
      setScale(settingsVa, sx, sy, sz);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native long createFromBufferNoMats(FloatBuffer var0, float var1, float var2, float var3, float var4, float var5, float var6, int var7);

   private static native long createSettingsFromArray(
      float[] var0, float var1, float var2, float var3, float var4, float var5, float var6, int var7, byte[] var8, long var9
   );

   private static native long createSettingsFromBuffer(
      FloatBuffer var0, float var1, float var2, float var3, float var4, float var5, float var6, int var7, byte[] var8, long var9
   );

   private static native float getActiveEdgeCosThresholdAngle(long var0);

   private static native int getBitsPerSample(long var0);

   private static native int getBlockSize(long var0);

   private static native float getMaxHeightValue(long var0);

   private static native float getMinHeightValue(long var0);

   private static native void getOffset(long var0, FloatBuffer var2);

   private static native int getSampleCount(long var0);

   private static native void getScale(long var0, FloatBuffer var2);

   private static native void setActiveEdgeCosThresholdAngle(long var0, float var2);

   private static native void setBitsPerSample(long var0, int var2);

   private static native void setBlockSize(long var0, int var2);

   private static native void setMaxHeightValue(long var0, float var2);

   private static native void setMinHeightValue(long var0, float var2);

   private static native void setOffset(long var0, float var2, float var3, float var4);

   private static native void setScale(long var0, float var2, float var3, float var4);
}
