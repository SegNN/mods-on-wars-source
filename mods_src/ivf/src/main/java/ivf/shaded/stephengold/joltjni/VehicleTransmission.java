package ivf.shaded.stephengold.joltjni;

public class VehicleTransmission extends VehicleTransmissionSettings {
   VehicleTransmission(JoltPhysicsObject container, long transmissionVa) {
      super(container, transmissionVa);
   }

   public boolean allowSleep() {
      long transmissionVa = this.va();
      return allowSleep(transmissionVa);
   }

   public float getClutchFriction() {
      long transmissionVa = this.va();
      return getClutchFriction(transmissionVa);
   }

   public int getCurrentGear() {
      long transmissionVa = this.va();
      return getCurrentGear(transmissionVa);
   }

   public float getCurrentRatio() {
      long transmissionVa = this.va();
      return getCurrentRatio(transmissionVa);
   }

   public boolean isSwitchingGear() {
      long transmissionVa = this.va();
      return isSwitchingGear(transmissionVa);
   }

   public void set(int currentGear, float clutchFriction) {
      long transmissionVa = this.va();
      set(transmissionVa, currentGear, clutchFriction);
   }

   public void update(float deltaTime, float rpm, float forwardInput, boolean canShiftUp) {
      long transmissionVa = this.va();
      update(transmissionVa, deltaTime, rpm, forwardInput, canShiftUp);
   }

   private static native boolean allowSleep(long var0);

   private static native float getClutchFriction(long var0);

   private static native int getCurrentGear(long var0);

   private static native float getCurrentRatio(long var0);

   private static native boolean isSwitchingGear(long var0);

   private static native void set(long var0, int var2, float var3);

   private static native void update(long var0, float var2, float var3, float var4, boolean var5);
}
