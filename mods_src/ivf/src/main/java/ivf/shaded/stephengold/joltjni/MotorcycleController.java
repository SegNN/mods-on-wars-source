package ivf.shaded.stephengold.joltjni;

public class MotorcycleController extends WheeledVehicleController {
   MotorcycleController(VehicleConstraint constraint, long controllerVa) {
      super(constraint, controllerVa);
   }

   public void enableLeanController(boolean enable) {
      long controllerVa = this.va();
      enableLeanController(controllerVa, enable);
   }

   public void enableLeanSteeringLimit(boolean enable) {
      long controllerVa = this.va();
      enableLeanSteeringLimit(controllerVa, enable);
   }

   public float getLeanSmoothingFactor() {
      long controllerVa = this.va();
      return getLeanSmoothingFactor(controllerVa);
   }

   public float getLeanSpringConstant() {
      long controllerVa = this.va();
      return getLeanSpringConstant(controllerVa);
   }

   public float getLeanSpringDamping() {
      long controllerVa = this.va();
      return getLeanSpringDamping(controllerVa);
   }

   public float getLeanSpringIntegrationCoefficient() {
      long controllerVa = this.va();
      return getLeanSpringIntegrationCoefficient(controllerVa);
   }

   public float getLeanSpringIntegrationCoefficientDecay() {
      long controllerVa = this.va();
      return getLeanSpringIntegrationCoefficientDecay(controllerVa);
   }

   public float getWheelBase() {
      long controllerVa = this.va();
      return getWheelBase(controllerVa);
   }

   public boolean isLeanControllerEnabled() {
      long controllerVa = this.va();
      return isLeanControllerEnabled(controllerVa);
   }

   public boolean isLeanSteeringLimitEnabled() {
      long controllerVa = this.va();
      return isLeanSteeringLimitEnabled(controllerVa);
   }

   public void setLeanSmoothingFactor(float factor) {
      long controllerVa = this.va();
      setLeanSmoothingFactor(controllerVa, factor);
   }

   public void setLeanSpringConstant(float constant) {
      long controllerVa = this.va();
      setLeanSpringConstant(controllerVa, constant);
   }

   public void setLeanSpringDamping(float damping) {
      long controllerVa = this.va();
      setLeanSpringDamping(controllerVa, damping);
   }

   public void setLeanSpringIntegrationCoefficient(float coefficient) {
      long controllerVa = this.va();
      setLeanSpringIntegrationCoefficient(controllerVa, coefficient);
   }

   public void setLeanSpringIntegrationCoefficientDecay(float decay) {
      long controllerVa = this.va();
      setLeanSpringIntegrationCoefficientDecay(controllerVa, decay);
   }

   private static native void enableLeanController(long var0, boolean var2);

   private static native void enableLeanSteeringLimit(long var0, boolean var2);

   private static native float getLeanSmoothingFactor(long var0);

   private static native float getLeanSpringConstant(long var0);

   private static native float getLeanSpringDamping(long var0);

   private static native float getLeanSpringIntegrationCoefficient(long var0);

   private static native float getLeanSpringIntegrationCoefficientDecay(long var0);

   private static native float getWheelBase(long var0);

   private static native boolean isLeanControllerEnabled(long var0);

   private static native boolean isLeanSteeringLimitEnabled(long var0);

   private static native void setLeanSmoothingFactor(long var0, float var2);

   private static native void setLeanSpringConstant(long var0, float var2);

   private static native void setLeanSpringDamping(long var0, float var2);

   private static native void setLeanSpringIntegrationCoefficient(long var0, float var2);

   private static native void setLeanSpringIntegrationCoefficientDecay(long var0, float var2);
}
