package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EMotorState;

public class SliderConstraint extends TwoBodyConstraint {
   SliderConstraint(long constraintVa) {
      this.setVirtualAddressAsCoOwner(constraintVa);
   }

   public float getCurrentPosition() {
      long constraintVa = this.va();
      return getCurrentPosition(constraintVa);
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

   public float getMaxFrictionForce() {
      long constraintVa = this.va();
      return getMaxFrictionForce(constraintVa);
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

   public float getTargetPosition() {
      long constraintVa = this.va();
      return getTargetPosition(constraintVa);
   }

   public float getTargetVelocity() {
      long constraintVa = this.va();
      return getTargetVelocity(constraintVa);
   }

   public boolean hasLimits() {
      long constraintVa = this.va();
      return hasLimits(constraintVa);
   }

   public void setLimits(float min, float max) {
      long constraintVa = this.va();
      setLimits(constraintVa, min, max);
   }

   public void setMaxFrictionForce(float force) {
      long constraintVa = this.va();
      setMaxFrictionForce(constraintVa, force);
   }

   public void setMotorState(EMotorState state) {
      long constraintVa = this.va();
      int ordinal = state.ordinal();
      setMotorState(constraintVa, ordinal);
   }

   public void setTargetPosition(float offset) {
      long constraintVa = this.va();
      setTargetPosition(constraintVa, offset);
   }

   public void setTargetVelocity(float velocity) {
      long constraintVa = this.va();
      setTargetVelocity(constraintVa, velocity);
   }

   private static native float getCurrentPosition(long var0);

   private static native float getLimitsMax(long var0);

   private static native float getLimitsMin(long var0);

   private static native long getLimitsSpringSettings(long var0);

   private static native float getMaxFrictionForce(long var0);

   private static native long getMotorSettings(long var0);

   private static native int getMotorState(long var0);

   private static native float getTargetPosition(long var0);

   private static native float getTargetVelocity(long var0);

   private static native boolean hasLimits(long var0);

   private static native void setLimits(long var0, float var2, float var3);

   private static native void setMaxFrictionForce(long var0, float var2);

   private static native void setMotorState(long var0, int var2);

   private static native void setTargetPosition(long var0, float var2);

   private static native void setTargetVelocity(long var0, float var2);
}
