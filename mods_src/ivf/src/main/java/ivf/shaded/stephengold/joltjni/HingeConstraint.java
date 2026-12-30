package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EMotorState;

public class HingeConstraint extends TwoBodyConstraint {
   HingeConstraint(long constraintVa) {
      this.setVirtualAddressAsCoOwner(constraintVa);
   }

   public float getCurrentAngle() {
      long constraintVa = this.va();
      return getCurrentAngle(constraintVa);
   }

   public float getLimitsMax() {
      long constraintVa = this.va();
      return getLimitsMax(constraintVa);
   }

   public float getLimitsMin() {
      long constraintVa = this.va();
      return getLimitsMin(constraintVa);
   }

   public SpringSettings getLimitsSpringSettings() {
      long constraintVa = this.va();
      long settingsVa = getLimitsSpringSettings(constraintVa);
      return new SpringSettings(this, settingsVa);
   }

   public float getMaxFrictionTorque() {
      long constraintVa = this.va();
      return getMaxFrictionTorque(constraintVa);
   }

   public MotorSettings getMotorSettings() {
      long constraintVa = this.va();
      long settingsVa = getMotorSettings(constraintVa);
      return new MotorSettings(this, settingsVa);
   }

   public EMotorState getMotorState() {
      long constraintVa = this.va();
      int ordinal = getMotorState(constraintVa);
      return EMotorState.values()[ordinal];
   }

   public float getTargetAngle() {
      long constraintVa = this.va();
      return getTargetAngle(constraintVa);
   }

   public float getTargetAngularVelocity() {
      long constraintVa = this.va();
      return getTargetAngularVelocity(constraintVa);
   }

   public boolean hasLimits() {
      long constraintVa = this.va();
      return hasLimits(constraintVa);
   }

   public void setLimits(float min, float max) {
      long constraintVa = this.va();
      setLimits(constraintVa, min, max);
   }

   public void setMaxFrictionTorque(float torque) {
      long constraintVa = this.va();
      setMaxFrictionTorque(constraintVa, torque);
   }

   public void setMotorState(EMotorState state) {
      long constraintVa = this.va();
      int ordinal = state.ordinal();
      setMotorState(constraintVa, ordinal);
   }

   public void setTargetAngle(float angle) {
      long constraintVa = this.va();
      setTargetAngle(constraintVa, angle);
   }

   public void setTargetAngularVelocity(float omega) {
      long constraintVa = this.va();
      setTargetAngularVelocity(constraintVa, omega);
   }

   private static native float getCurrentAngle(long var0);

   private static native float getLimitsMax(long var0);

   private static native float getLimitsMin(long var0);

   private static native long getLimitsSpringSettings(long var0);

   private static native float getMaxFrictionTorque(long var0);

   private static native long getMotorSettings(long var0);

   private static native int getMotorState(long var0);

   private static native float getTargetAngle(long var0);

   private static native float getTargetAngularVelocity(long var0);

   private static native boolean hasLimits(long var0);

   private static native void setLimits(long var0, float var2, float var3);

   private static native void setMaxFrictionTorque(long var0, float var2);

   private static native void setMotorState(long var0, int var2);

   private static native void setTargetAngle(long var0, float var2);

   private static native void setTargetAngularVelocity(long var0, float var2);
}
