package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EShapeSubType;
import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsMaterial;

public class SphereShapeSettings extends ConvexShapeSettings {
   public SphereShapeSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Sphere);
   }

   public SphereShapeSettings(float radius) {
      this(radius, null);
   }

   public SphereShapeSettings(float radius, ConstPhysicsMaterial material) {
      long materialVa = material == null ? 0L : material.targetVaOrZero();
      long settingsVa = createSphereShapeSettings(radius, materialVa);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Sphere);
   }

   SphereShapeSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.Sphere);
   }

   public SphereShapeSettings(SphereShapeSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EShapeSubType.Sphere);
   }

   public float getRadius() {
      long settingsVa = this.va();
      return getRadius(settingsVa);
   }

   public void set(SphereShapeSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public void setRadius(float radius) {
      long settingsVa = this.va();
      setRadius(settingsVa, radius);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native long createSphereShapeSettings(float var0, long var1);

   private static native float getRadius(long var0);

   private static native void setRadius(long var0, float var2);
}
