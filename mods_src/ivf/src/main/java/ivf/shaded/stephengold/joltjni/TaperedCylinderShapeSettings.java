package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EShapeSubType;

public class TaperedCylinderShapeSettings extends ConvexShapeSettings {
   public TaperedCylinderShapeSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.TaperedCylinder);
   }

   public TaperedCylinderShapeSettings(float halfHeight, float topRadius, float bottomRadius) {
      this(halfHeight, topRadius, bottomRadius, 0.05F);
   }

   public TaperedCylinderShapeSettings(float halfHeight, float topRadius, float bottomRadius, float convexRadius) {
      this(halfHeight, topRadius, bottomRadius, convexRadius, null);
   }

   public TaperedCylinderShapeSettings(float halfHeight, float topRadius, float bottomRadius, float convexRadius, PhysicsMaterial material) {
      long materialVa = material == null ? 0L : material.va();
      long settingsVa = createShapeSettings(halfHeight, topRadius, bottomRadius, convexRadius, materialVa);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.TaperedCylinder);
   }

   TaperedCylinderShapeSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.TaperedCylinder);
   }

   public TaperedCylinderShapeSettings(TaperedCylinderShapeSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EShapeSubType.TaperedCylinder);
   }

   public float getBottomRadius() {
      long settingsVa = this.va();
      return getBottomRadius(settingsVa);
   }

   public float getConvexRadius() {
      long settingsVa = this.va();
      return getConvexRadius(settingsVa);
   }

   public float getHalfHeight() {
      long settingsVa = this.va();
      return getHalfHeight(settingsVa);
   }

   public float getTopRadius() {
      long settingsVa = this.va();
      return getTopRadius(settingsVa);
   }

   public void set(TaperedCylinderShapeSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public void setBottomRadius(float radius) {
      long settingsVa = this.va();
      setBottomRadius(settingsVa, radius);
   }

   public void setConvexRadius(float radius) {
      long settingsVa = this.va();
      setConvexRadius(settingsVa, radius);
   }

   public void setHalfHeight(float halfHeight) {
      long settingsVa = this.va();
      setHalfHeight(settingsVa, halfHeight);
   }

   public void setTopRadius(float radius) {
      long settingsVa = this.va();
      setTopRadius(settingsVa, radius);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native long createShapeSettings(float var0, float var1, float var2, float var3, long var4);

   private static native float getBottomRadius(long var0);

   private static native float getConvexRadius(long var0);

   private static native float getHalfHeight(long var0);

   private static native float getTopRadius(long var0);

   private static native void setBottomRadius(long var0, float var2);

   private static native void setConvexRadius(long var0, float var2);

   private static native void setHalfHeight(long var0, float var2);

   private static native void setTopRadius(long var0, float var2);
}
