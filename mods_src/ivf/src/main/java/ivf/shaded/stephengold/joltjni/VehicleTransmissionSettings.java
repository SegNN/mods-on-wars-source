package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.ETransmissionMode;
import ivf.shaded.stephengold.joltjni.readonly.ConstVehicleTransmissionSettings;

public class VehicleTransmissionSettings extends JoltPhysicsObject implements ConstVehicleTransmissionSettings {
   public VehicleTransmissionSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddress(settingsVa, () -> free(settingsVa));
   }

   VehicleTransmissionSettings(JoltPhysicsObject vehicle, long settingsVa) {
      super(vehicle, settingsVa);
   }

   public VehicleTransmissionSettings(ConstVehicleTransmissionSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public void restoreBinaryState(StreamIn stream) {
      long settingsVa = this.va();
      long streamVa = stream.va();
      restoreBinaryState(settingsVa, streamVa);
   }

   public void set(ConstVehicleTransmissionSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setClutchReleaseTime(float latency) {
      long settingsVa = this.va();
      setClutchReleaseTime(settingsVa, latency);
   }

   public void setClutchStrength(float strength) {
      long settingsVa = this.va();
      setClutchStrength(settingsVa, strength);
   }

   public void setGearRatios(float... ratios) {
      long settingsVa = this.va();
      setGearRatios(settingsVa, ratios);
   }

   public void setMode(ETransmissionMode mode) {
      long settingsVa = this.va();
      int ordinal = mode.ordinal();
      setMode(settingsVa, ordinal);
   }

   public void setReverseGearRatios(float... ratios) {
      long settingsVa = this.va();
      setReverseGearRatios(settingsVa, ratios);
   }

   public void setShiftDownRpm(float rpm) {
      long settingsVa = this.va();
      setShiftDownRpm(settingsVa, rpm);
   }

   public void setShiftUpRpm(float rpm) {
      long settingsVa = this.va();
      setShiftUpRpm(settingsVa, rpm);
   }

   public void setSwitchLatency(float latency) {
      long settingsVa = this.va();
      setSwitchLatency(settingsVa, latency);
   }

   public void setSwitchTime(float latency) {
      long settingsVa = this.va();
      setSwitchTime(settingsVa, latency);
   }

   @Override
   public float getClutchReleaseTime() {
      long settingsVa = this.va();
      return getClutchReleaseTime(settingsVa);
   }

   @Override
   public float getClutchStrength() {
      long settingsVa = this.va();
      return getClutchStrength(settingsVa);
   }

   @Override
   public float[] getGearRatios() {
      long settingsVa = this.va();
      return getGearRatios(settingsVa);
   }

   @Override
   public ETransmissionMode getMode() {
      long settingsVa = this.va();
      int ordinal = getMode(settingsVa);
      return ETransmissionMode.values()[ordinal];
   }

   @Override
   public float[] getReverseGearRatios() {
      long settingsVa = this.va();
      return getReverseGearRatios(settingsVa);
   }

   @Override
   public float getShiftDownRpm() {
      long settingsVa = this.va();
      return getShiftDownRpm(settingsVa);
   }

   @Override
   public float getShiftUpRpm() {
      long settingsVa = this.va();
      return getShiftUpRpm(settingsVa);
   }

   @Override
   public float getSwitchLatency() {
      long settingsVa = this.va();
      return getSwitchLatency(settingsVa);
   }

   @Override
   public float getSwitchTime() {
      long settingsVa = this.va();
      return getSwitchTime(settingsVa);
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long settingsVa = this.va();
      long streamVa = stream.va();
      saveBinaryState(settingsVa, streamVa);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native float getClutchReleaseTime(long var0);

   private static native float getClutchStrength(long var0);

   private static native float[] getGearRatios(long var0);

   private static native int getMode(long var0);

   private static native float[] getReverseGearRatios(long var0);

   private static native float getShiftDownRpm(long var0);

   private static native float getShiftUpRpm(long var0);

   private static native float getSwitchLatency(long var0);

   private static native float getSwitchTime(long var0);

   private static native void restoreBinaryState(long var0, long var2);

   private static native void saveBinaryState(long var0, long var2);

   private static native void setClutchReleaseTime(long var0, float var2);

   private static native void setClutchStrength(long var0, float var2);

   private static native void setGearRatios(long var0, float[] var2);

   private static native void setMode(long var0, int var2);

   private static native void setReverseGearRatios(long var0, float[] var2);

   private static native void setShiftDownRpm(long var0, float var2);

   private static native void setShiftUpRpm(long var0, float var2);

   private static native void setSwitchLatency(long var0, float var2);

   private static native void setSwitchTime(long var0, float var2);
}
