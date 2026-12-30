package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EShapeSubType;

public class CylinderShapeSettings extends ConvexShapeSettings {
   public CylinderShapeSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Cylinder);
   }

   public CylinderShapeSettings(CylinderShapeSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EShapeSubType.Cylinder);
   }

   public CylinderShapeSettings(float halfHeight, float radius) {
      this(halfHeight, radius, 0.05F);
   }

   public CylinderShapeSettings(float halfHeight, float radius, float convexRadius) {
      this(halfHeight, radius, convexRadius, null);
   }

   public CylinderShapeSettings(float halfHeight, float radius, float convexRadius, PhysicsMaterial material) {
      long materialVa = material == null ? 0L : material.va();
      long settingsVa = create(halfHeight, radius, convexRadius, materialVa);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Cylinder);
   }

   CylinderShapeSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Cylinder);
   }

   public float getConvexRadius() {
      long settingsVa = this.va();
      return getConvexRadius(settingsVa);
   }

   public float getHalfHeight() {
      long settingsVa = this.va();
      return getHalfHeight(settingsVa);
   }

   public float getRadius() {
      long settingsVa = this.va();
      return getRadius(settingsVa);
   }

   public void set(CylinderShapeSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public void setConvexRadius(float radius) {
      long settingsVa = this.va();
      setConvexRadius(settingsVa, radius);
   }

   public void setHalfHeight(float halfHeight) {
      long settingsVa = this.va();
      setHalfHeight(settingsVa, halfHeight);
   }

   public void setRadius(float radius) {
      long settingsVa = this.va();
      setRadius(settingsVa, radius);
   }

   private static native void assign(long var0, long var2);

   private static native long create(float var0, float var1, float var2, long var3);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native float getConvexRadius(long var0);

   private static native float getHalfHeight(long var0);

   private static native float getRadius(long var0);

   private static native void setConvexRadius(long var0, float var2);

   private static native void setHalfHeight(long var0, float var2);

   private static native void setRadius(long var0, float var2);
}
