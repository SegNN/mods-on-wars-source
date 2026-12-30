package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EShapeSubType;

public class CapsuleShapeSettings extends ConvexShapeSettings {
   public CapsuleShapeSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Capsule);
   }

   public CapsuleShapeSettings(CapsuleShapeSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EShapeSubType.Capsule);
   }

   public CapsuleShapeSettings(float halfHeight, float radius) {
      this(halfHeight, radius, null);
   }

   public CapsuleShapeSettings(float halfHeight, float radius, PhysicsMaterial material) {
      long materialVa = material == null ? 0L : material.va();
      long settingsVa = create(halfHeight, radius, materialVa);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Capsule);
   }

   CapsuleShapeSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Capsule);
   }

   public float getHalfHeightOfCylinder() {
      long settingsVa = this.va();
      return getHalfHeightOfCylinder(settingsVa);
   }

   public float getRadius() {
      long settingsVa = this.va();
      return getRadius(settingsVa);
   }

   public void set(CapsuleShapeSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public void setHalfHeightOfCylinder(float halfHeight) {
      long settingsVa = this.va();
      setHalfHeightOfCylinder(settingsVa, halfHeight);
   }

   public void setRadius(float radius) {
      long settingsVa = this.va();
      setRadius(settingsVa, radius);
   }

   private static native void assign(long var0, long var2);

   private static native long create(float var0, float var1, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native float getHalfHeightOfCylinder(long var0);

   private static native float getRadius(long var0);

   private static native void setHalfHeightOfCylinder(long var0, float var2);

   private static native void setRadius(long var0, float var2);
}
