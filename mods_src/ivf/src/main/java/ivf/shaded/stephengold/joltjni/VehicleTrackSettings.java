package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstVehicleTrackSettings;

public class VehicleTrackSettings extends JoltPhysicsObject implements ConstVehicleTrackSettings {
   public VehicleTrackSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddress(settingsVa, () -> free(settingsVa));
   }

   VehicleTrackSettings(JoltPhysicsObject container, long settingsVa) {
      super(container, settingsVa);
   }

   public VehicleTrackSettings(ConstVehicleTrackSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public void addWheel(int wheelIndex) {
      long settingsVa = this.va();
      addWheel(settingsVa, wheelIndex);
   }

   public void set(ConstVehicleTrackSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setAngularDamping(float factor) {
      long settingsVa = this.va();
      setAngularDamping(settingsVa, factor);
   }

   public void setDifferentialRatio(float ratio) {
      long settingsVa = this.va();
      setDifferentialRatio(settingsVa, ratio);
   }

   public void setDrivenWheel(int wheelIndex) {
      long settingsVa = this.va();
      setDrivenWheel(settingsVa, wheelIndex);
   }

   public void setInertia(float inertia) {
      long settingsVa = this.va();
      setInertia(settingsVa, inertia);
   }

   @Override
   public float getAngularDamping() {
      long settingsVa = this.va();
      return getAngularDamping(settingsVa);
   }

   @Override
   public float getDifferentialRatio() {
      long settingsVa = this.va();
      return getDifferentialRatio(settingsVa);
   }

   @Override
   public int getDrivenWheel() {
      long settingsVa = this.va();
      return getDrivenWheel(settingsVa);
   }

   @Override
   public float getInertia() {
      long settingsVa = this.va();
      return getInertia(settingsVa);
   }

   @Override
   public int getNumWheels() {
      long settingsVa = this.va();
      return getNumWheels(settingsVa);
   }

   private static native void addWheel(long var0, int var2);

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native float getAngularDamping(long var0);

   private static native float getDifferentialRatio(long var0);

   private static native int getDrivenWheel(long var0);

   private static native float getInertia(long var0);

   private static native int getNumWheels(long var0);

   private static native void setAngularDamping(long var0, float var2);

   private static native void setDifferentialRatio(long var0, float var2);

   private static native void setDrivenWheel(long var0, int var2);

   private static native void setInertia(long var0, float var2);
}
