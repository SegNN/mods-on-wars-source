package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstMotorcycleControllerSettings;

public class MotorcycleControllerSettings extends WheeledVehicleControllerSettings implements ConstMotorcycleControllerSettings {
   public MotorcycleControllerSettings() {
      super(false);
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa);
   }

   MotorcycleControllerSettings(long controllerSettingsVa) {
      super(false);
      this.setVirtualAddressAsCoOwner(controllerSettingsVa);
   }

   public MotorcycleControllerSettings(ConstMotorcycleControllerSettings original) {
      super(false);
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa);
   }

   public void set(ConstMotorcycleControllerSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setLeanSmoothingFactor(float factor) {
      long settingsVa = this.va();
      setLeanSmoothingFactor(settingsVa, factor);
   }

   public void setLeanSpringConstant(float k) {
      long settingsVa = this.va();
      setLeanSpringConstant(settingsVa, k);
   }

   public void setLeanSpringDamping(float damping) {
      long settingsVa = this.va();
      setLeanSpringDamping(settingsVa, damping);
   }

   public void setLeanSpringIntegrationCoefficient(float coefficient) {
      long settingsVa = this.va();
      setLeanSpringIntegrationCoefficient(settingsVa, coefficient);
   }

   public void setLeanSpringIntegrationCoefficientDecay(float decay) {
      long settingsVa = this.va();
      setLeanSpringIntegrationCoefficientDecay(settingsVa, decay);
   }

   public void setMaxLeanAngle(float angle) {
      long settingsVa = this.va();
      setMaxLeanAngle(settingsVa, angle);
   }

   @Override
   public float getLeanSmoothingFactor() {
      long settingsVa = this.va();
      return getLeanSmoothingFactor(settingsVa);
   }

   @Override
   public float getLeanSpringConstant() {
      long settingsVa = this.va();
      return getLeanSpringConstant(settingsVa);
   }

   @Override
   public float getLeanSpringDamping() {
      long settingsVa = this.va();
      return getLeanSpringDamping(settingsVa);
   }

   @Override
   public float getLeanSpringIntegrationCoefficient() {
      long settingsVa = this.va();
      return getLeanSpringIntegrationCoefficient(settingsVa);
   }

   @Override
   public float getLeanSpringIntegrationCoefficientDecay() {
      long settingsVa = this.va();
      return getLeanSpringIntegrationCoefficientDecay(settingsVa);
   }

   @Override
   public float getMaxLeanAngle() {
      long settingsVa = this.va();
      return getMaxLeanAngle(settingsVa);
   }

   @Override
   int controllerTypeOrdinal() {
      return 2;
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native float getLeanSmoothingFactor(long var0);

   private static native float getLeanSpringConstant(long var0);

   private static native float getLeanSpringDamping(long var0);

   private static native float getLeanSpringIntegrationCoefficient(long var0);

   private static native float getLeanSpringIntegrationCoefficientDecay(long var0);

   private static native float getMaxLeanAngle(long var0);

   private static native void setLeanSmoothingFactor(long var0, float var2);

   private static native void setLeanSpringConstant(long var0, float var2);

   private static native void setLeanSpringDamping(long var0, float var2);

   private static native void setLeanSpringIntegrationCoefficient(long var0, float var2);

   private static native void setLeanSpringIntegrationCoefficientDecay(long var0, float var2);

   private static native void setMaxLeanAngle(long var0, float var2);
}
