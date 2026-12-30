package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstVehicleDifferentialSettings;

public class VehicleDifferentialSettings extends JoltPhysicsObject implements ConstVehicleDifferentialSettings {
   public VehicleDifferentialSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddress(settingsVa, () -> free(settingsVa));
   }

   VehicleDifferentialSettings(JoltPhysicsObject container, long settingsVa) {
      super(container, settingsVa);
   }

   public VehicleDifferentialSettings(ConstVehicleDifferentialSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public void set(ConstVehicleDifferentialSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setDifferentialRatio(float ratio) {
      long settingsVa = this.va();
      setDifferentialRatio(settingsVa, ratio);
   }

   public float setEngineTorqueRatio(float fraction) {
      long settingsVa = this.va();
      setEngineTorqueRatio(settingsVa, fraction);
      return fraction;
   }

   public void setLeftRightSplit(float rightFraction) {
      long settingsVa = this.va();
      setLeftRightSplit(settingsVa, rightFraction);
   }

   public void setLeftWheel(int wheelIndex) {
      long settingsVa = this.va();
      setLeftWheel(settingsVa, wheelIndex);
   }

   public void setLimitedSlipRatio(float ratio) {
      long settingsVa = this.va();
      setLimitedSlipRatio(settingsVa, ratio);
   }

   public void setRightWheel(int wheelIndex) {
      long settingsVa = this.va();
      setRightWheel(settingsVa, wheelIndex);
   }

   @Override
   public float getDifferentialRatio() {
      long settingsVa = this.va();
      return getDifferentialRatio(settingsVa);
   }

   @Override
   public float getEngineTorqueRatio() {
      long settingsVa = this.va();
      return getEngineTorqueRatio(settingsVa);
   }

   @Override
   public float getLeftRightSplit() {
      long settingsVa = this.va();
      return getLeftRightSplit(settingsVa);
   }

   @Override
   public int getLeftWheel() {
      long settingsVa = this.va();
      return getLeftWheel(settingsVa);
   }

   @Override
   public float getLimitedSlipRatio() {
      long settingsVa = this.va();
      return getLimitedSlipRatio(settingsVa);
   }

   @Override
   public int getRightWheel() {
      long settingsVa = this.va();
      return getRightWheel(settingsVa);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native float getDifferentialRatio(long var0);

   private static native float getEngineTorqueRatio(long var0);

   private static native float getLeftRightSplit(long var0);

   private static native int getLeftWheel(long var0);

   private static native float getLimitedSlipRatio(long var0);

   private static native int getRightWheel(long var0);

   private static native void setDifferentialRatio(long var0, float var2);

   private static native void setEngineTorqueRatio(long var0, float var2);

   private static native void setLeftRightSplit(long var0, float var2);

   private static native void setLeftWheel(long var0, int var2);

   private static native void setLimitedSlipRatio(long var0, float var2);

   private static native void setRightWheel(long var0, int var2);
}
