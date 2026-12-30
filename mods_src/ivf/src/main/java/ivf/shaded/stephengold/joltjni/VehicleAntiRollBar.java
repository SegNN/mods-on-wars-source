package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstVehicleAntiRollBar;

public class VehicleAntiRollBar extends JoltPhysicsObject implements ConstVehicleAntiRollBar {
   public VehicleAntiRollBar() {
      long settingsVa = createDefault();
      this.setVirtualAddress(settingsVa, () -> free(settingsVa));
   }

   public VehicleAntiRollBar(ConstVehicleAntiRollBar original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   VehicleAntiRollBar(JoltPhysicsObject container, long barVa) {
      super(container, barVa);
   }

   public void restoreBinaryState(StreamIn stream) {
      long settingsVa = this.va();
      long streamVa = stream.va();
      restoreBinaryState(settingsVa, streamVa);
   }

   public VehicleAntiRollBar set(ConstVehicleAntiRollBar source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
      return this;
   }

   public VehicleAntiRollBar setLeftWheel(int wheelIndex) {
      long barVa = this.va();
      setLeftWheel(barVa, wheelIndex);
      return this;
   }

   public VehicleAntiRollBar setRightWheel(int wheelIndex) {
      long barVa = this.va();
      setRightWheel(barVa, wheelIndex);
      return this;
   }

   public VehicleAntiRollBar setStiffness(float stiffness) {
      long barVa = this.va();
      setStiffness(barVa, stiffness);
      return this;
   }

   @Override
   public int getLeftWheel() {
      long barVa = this.va();
      return getLeftWheel(barVa);
   }

   @Override
   public int getRightWheel() {
      long barVa = this.va();
      return getRightWheel(barVa);
   }

   @Override
   public float getStiffness() {
      long barVa = this.va();
      return getStiffness(barVa);
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long barVa = this.va();
      long streamVa = stream.va();
      saveBinaryState(barVa, streamVa);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native int getLeftWheel(long var0);

   private static native int getRightWheel(long var0);

   private static native float getStiffness(long var0);

   private static native void restoreBinaryState(long var0, long var2);

   private static native void saveBinaryState(long var0, long var2);

   private static native void setLeftWheel(long var0, int var2);

   private static native void setRightWheel(long var0, int var2);

   private static native void setStiffness(long var0, float var2);
}
