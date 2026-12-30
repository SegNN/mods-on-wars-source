package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstTrackedVehicleControllerSettings;

public class TrackedVehicleControllerSettings extends VehicleControllerSettings implements ConstTrackedVehicleControllerSettings {
   public TrackedVehicleControllerSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa);
   }

   TrackedVehicleControllerSettings(long controllerSettingsVa) {
      this.setVirtualAddressAsCoOwner(controllerSettingsVa);
   }

   public TrackedVehicleControllerSettings(ConstTrackedVehicleControllerSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa);
   }

   public void set(ConstTrackedVehicleControllerSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   @Override
   public VehicleEngineSettings getEngine() {
      long controllerSettingsVa = this.va();
      long engineVa = getEngine(controllerSettingsVa);
      return new VehicleEngineSettings(this, engineVa);
   }

   @Override
   public int getNumTracks() {
      long controllerSettingsVa = this.va();
      return getNumTracks(controllerSettingsVa);
   }

   @Override
   public VehicleTrackSettings getTrack(int index) {
      assert index == 0 || index == 1 : index;

      long controllerSettingsVa = this.va();
      long trackVa = getTrack(controllerSettingsVa, index);
      return new VehicleTrackSettings(this, trackVa);
   }

   @Override
   public VehicleTransmissionSettings getTransmission() {
      long controllerSettingsVa = this.va();
      long transmissionVa = getTransmission(controllerSettingsVa);
      return new VehicleTransmissionSettings(this, transmissionVa);
   }

   @Override
   int controllerTypeOrdinal() {
      return 3;
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native long getEngine(long var0);

   private static native int getNumTracks(long var0);

   private static native long getTrack(long var0, int var2);

   private static native long getTransmission(long var0);
}
