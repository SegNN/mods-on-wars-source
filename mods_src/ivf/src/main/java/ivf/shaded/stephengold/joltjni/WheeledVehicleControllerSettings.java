package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstWheeledVehicleControllerSettings;

public class WheeledVehicleControllerSettings extends VehicleControllerSettings implements ConstWheeledVehicleControllerSettings {
   public WheeledVehicleControllerSettings() {
      long controllerSettingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(controllerSettingsVa);
   }

   WheeledVehicleControllerSettings(boolean dummy) {
   }

   WheeledVehicleControllerSettings(long controllerSettingsVa) {
      this.setVirtualAddressAsCoOwner(controllerSettingsVa);
   }

   public WheeledVehicleControllerSettings(ConstWheeledVehicleControllerSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa);
   }

   public void set(ConstWheeledVehicleControllerSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setDifferentialLimitedSlipRatio(float ratio) {
      long controllerSettingsVa = this.va();
      setDifferentialLimitedSlipRatio(controllerSettingsVa, ratio);
   }

   public void setNumDifferentials(int count) {
      long controllerSettingsVa = this.va();
      setNumDifferentials(controllerSettingsVa, count);
   }

   @Override
   public VehicleDifferentialSettings getDifferential(int index) {
      long controllerSettingsVa = this.va();
      long differentialVa = getDifferential(controllerSettingsVa, index);
      return new VehicleDifferentialSettings(this, differentialVa);
   }

   @Override
   public float getDifferentialLimitedSlipRatio() {
      long controllerSettingsVa = this.va();
      return getDifferentialLimitedSlipRatio(controllerSettingsVa);
   }

   @Override
   public VehicleEngineSettings getEngine() {
      long controllerSettingsVa = this.va();
      long engineVa = getEngine(controllerSettingsVa);
      return new VehicleEngineSettings(this, engineVa);
   }

   @Override
   public int getNumDifferentials() {
      long controllerSettingsVa = this.va();
      return countDifferentials(controllerSettingsVa);
   }

   @Override
   public VehicleTransmissionSettings getTransmission() {
      long controllerSettingsVa = this.va();
      long transmissionVa = getTransmission(controllerSettingsVa);
      return new VehicleTransmissionSettings(this, transmissionVa);
   }

   @Override
   int controllerTypeOrdinal() {
      return 4;
   }

   private static native void assign(long var0, long var2);

   private static native int countDifferentials(long var0);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native long getDifferential(long var0, int var2);

   private static native float getDifferentialLimitedSlipRatio(long var0);

   private static native long getEngine(long var0);

   private static native long getTransmission(long var0);

   private static native void setDifferentialLimitedSlipRatio(long var0, float var2);

   private static native void setNumDifferentials(long var0, int var2);
}
