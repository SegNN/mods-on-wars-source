package ivf.shaded.stephengold.joltjni;

public class VehicleEngine extends VehicleEngineSettings {
   VehicleEngine(JoltPhysicsObject container, long engineVa) {
      super(container, engineVa);
   }

   public boolean allowSleep() {
      long engineVa = this.va();
      return allowSleep(engineVa);
   }

   public void applyDamping(float deltaTime) {
      long engineVa = this.va();
      applyDamping(engineVa, deltaTime);
   }

   public void applyTorque(float torque, float deltaTime) {
      long engineVa = this.va();
      applyTorque(engineVa, torque, deltaTime);
   }

   public void clampRpm() {
      long engineVa = this.va();
      clampRpm(engineVa);
   }

   public float getAngularVelocity() {
      long engineVa = this.va();
      return getAngularVelocity(engineVa);
   }

   public float getCurrentRpm() {
      long engineVa = this.va();
      return getCurrentRpm(engineVa);
   }

   public float getTorque(float acceleration) {
      long engineVa = this.va();
      return getTorque(engineVa, acceleration);
   }

   public void setCurrentRpm(float rpm) {
      long engineVa = this.va();
      setCurrentRpm(engineVa, rpm);
   }

   private static native boolean allowSleep(long var0);

   private static native void applyDamping(long var0, float var2);

   private static native void applyTorque(long var0, float var2, float var3);

   private static native void clampRpm(long var0);

   private static native float getAngularVelocity(long var0);

   private static native float getCurrentRpm(long var0);

   private static native float getTorque(long var0, float var2);

   private static native void setCurrentRpm(long var0, float var2);
}
