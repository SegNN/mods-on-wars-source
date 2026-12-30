package ivf.shaded.stephengold.joltjni;

public class WheeledVehicleController extends VehicleController {
   private TireMaxImpulseCallback tmiCallback;

   WheeledVehicleController(VehicleConstraint constraint, long controllerVa) {
      super(constraint, controllerVa);
   }

   public float getBrakeInput() {
      long controllerVa = this.va();
      return getBrakeInput(controllerVa);
   }

   public VehicleDifferentialSettings[] getDifferentials() {
      long controllerVa = this.va();
      int numDifferentials = countDifferentials(controllerVa);
      VehicleDifferentialSettings[] result = new VehicleDifferentialSettings[numDifferentials];
      JoltPhysicsObject container = this.getContainingObject();

      for (int i = 0; i < numDifferentials; i++) {
         long settingsVa = getDifferential(controllerVa, i);
         result[i] = new VehicleDifferentialSettings(container, settingsVa);
      }

      return result;
   }

   public VehicleEngine getEngine() {
      long controllerVa = this.va();
      long engineVa = getEngine(controllerVa);
      JoltPhysicsObject container = this.getContainingObject();
      return new VehicleEngine(container, engineVa);
   }

   public float getForwardInput() {
      long controllerVa = this.va();
      return getForwardInput(controllerVa);
   }

   public float getHandBrakeInput() {
      long controllerVa = this.va();
      return getHandBrakeInput(controllerVa);
   }

   public float getRightInput() {
      long controllerVa = this.va();
      return getRightInput(controllerVa);
   }

   public VehicleTransmission getTransmission() {
      long controllerVa = this.va();
      long transmissionVa = getTransmission(controllerVa);
      JoltPhysicsObject container = this.getContainingObject();
      return new VehicleTransmission(container, transmissionVa);
   }

   public void setBrakeInput(float pressure) {
      long controllerVa = this.va();
      setBrakeInput(controllerVa, pressure);
   }

   public void setDifferentialLimitedSlipRatio(float ratio) {
      long controllerVa = this.va();
      setDifferentialLimitedSlipRatio(controllerVa, ratio);
   }

   public void setDriverInput(float forward, float right, float brake, float handBrake) {
      long controllerVa = this.va();
      setDriverInput(controllerVa, forward, right, brake, handBrake);
   }

   public void setForwardInput(float forward) {
      long controllerVa = this.va();
      setForwardInput(controllerVa, forward);
   }

   public void setHandBrakeInput(float pressure) {
      long controllerVa = this.va();
      setHandBrakeInput(controllerVa, pressure);
   }

   public void setRightInput(float right) {
      long controllerVa = this.va();
      setRightInput(controllerVa, right);
   }

   public void setTireMaxImpulseCallback(TireMaxImpulseCallback callback) {
      this.tmiCallback = callback;
      long controllerVa = this.va();
      long callbackVa = callback.va();
      setTireMaxImpulseCallback(controllerVa, callbackVa);
   }

   private static native int countDifferentials(long var0);

   private static native float getBrakeInput(long var0);

   private static native long getDifferential(long var0, int var2);

   private static native long getEngine(long var0);

   private static native float getForwardInput(long var0);

   private static native float getHandBrakeInput(long var0);

   private static native float getRightInput(long var0);

   private static native long getTransmission(long var0);

   private static native void setBrakeInput(long var0, float var2);

   private static native void setDifferentialLimitedSlipRatio(long var0, float var2);

   private static native void setDriverInput(long var0, float var2, float var3, float var4, float var5);

   private static native void setForwardInput(long var0, float var2);

   private static native void setHandBrakeInput(long var0, float var2);

   private static native void setRightInput(long var0, float var2);

   private static native void setTireMaxImpulseCallback(long var0, long var2);
}
