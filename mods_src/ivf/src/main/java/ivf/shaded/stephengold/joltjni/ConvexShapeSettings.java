package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstConvexShapeSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsMaterial;

public abstract class ConvexShapeSettings extends ShapeSettings implements ConstConvexShapeSettings {
   ConvexShapeSettings() {
   }

   public void setDensity(float density) {
      long settingsVa = this.va();
      setDensity(settingsVa, density);
   }

   public void setMaterial(ConstPhysicsMaterial material) {
      long settingsVa = this.va();
      long materialVa = material == null ? 0L : material.targetVaOrZero();
      setMaterial(settingsVa, materialVa);
   }

   @Override
   public float getDensity() {
      long settingsVa = this.va();
      return getDensity(settingsVa);
   }

   @Override
   public ConstPhysicsMaterial getMaterial() {
      long settingsVa = this.va();
      long materialVa = getMaterial(settingsVa);
      ConstPhysicsMaterial result;
      if (materialVa == 0L) {
         result = null;
      } else {
         result = new PhysicsMaterial(materialVa);
      }

      return result;
   }

   private static native float getDensity(long var0);

   private static native long getMaterial(long var0);

   private static native void setDensity(long var0, float var2);

   private static native void setMaterial(long var0, long var2);
}
