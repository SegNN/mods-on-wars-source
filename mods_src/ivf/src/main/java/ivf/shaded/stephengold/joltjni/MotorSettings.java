package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstMotorSettings;

public final class MotorSettings extends JoltPhysicsObject implements ConstMotorSettings {
   public MotorSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddress(settingsVa, () -> free(settingsVa));
   }

   public MotorSettings(ConstMotorSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public MotorSettings(float frequency, float damping) {
      long settingsVa = createUnlimited(frequency, damping);
      this.setVirtualAddress(settingsVa, () -> free(settingsVa));
   }

   public MotorSettings(float frequency, float damping, float forceLimit, float torqueLimit) {
      long settingsVa = createLimited(frequency, damping, forceLimit, torqueLimit);
      this.setVirtualAddress(settingsVa, () -> free(settingsVa));
   }

   MotorSettings(JoltPhysicsObject container, long settingsVa) {
      super(container, settingsVa);
   }

   public void set(ConstMotorSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setForceLimit(float limit) {
      long settingsVa = this.va();
      setForceLimit(settingsVa, limit);
   }

   public void setForceLimits(float min, float max) {
      long settingsVa = this.va();
      setForceLimits(settingsVa, min, max);
   }

   public void setMaxForceLimit(float force) {
      long settingsVa = this.va();
      setMaxForceLimit(settingsVa, force);
   }

   public void setMaxTorqueLimit(float torque) {
      long settingsVa = this.va();
      setMaxTorqueLimit(settingsVa, torque);
   }

   public void setMinForceLimit(float force) {
      long settingsVa = this.va();
      setMinForceLimit(settingsVa, force);
   }

   public void setMinTorqueLimit(float torque) {
      long settingsVa = this.va();
      setMinTorqueLimit(settingsVa, torque);
   }

   public void setTorqueLimit(float limit) {
      long settingsVa = this.va();
      setTorqueLimit(settingsVa, limit);
   }

   public void setTorqueLimits(float min, float max) {
      long settingsVa = this.va();
      setTorqueLimits(settingsVa, min, max);
   }

   public Constraint getConstraint() {
      JoltPhysicsObject container = this.getContainingObject();
      Constraint result;
      if (container instanceof ConstraintRef) {
         result = ((ConstraintRef)container).getPtr();
      } else {
         result = null;
      }

      return result;
   }

   public ConstraintSettings getConstraintSettings() {
      JoltPhysicsObject container = this.getContainingObject();
      ConstraintSettings result;
      if (container instanceof ConstraintSettingsRef) {
         result = ((ConstraintSettingsRef)container).getPtr();
      } else {
         result = null;
      }

      return result;
   }

   @Override
   public float getMaxForceLimit() {
      long settingsVa = this.va();
      return getMaxForceLimit(settingsVa);
   }

   @Override
   public float getMaxTorqueLimit() {
      long settingsVa = this.va();
      return getMaxTorqueLimit(settingsVa);
   }

   @Override
   public float getMinForceLimit() {
      long settingsVa = this.va();
      return getMinForceLimit(settingsVa);
   }

   @Override
   public float getMinTorqueLimit() {
      long settingsVa = this.va();
      return getMinTorqueLimit(settingsVa);
   }

   public SpringSettings getSpringSettings() {
      long motorSettingsVa = this.va();
      long springSettingsVa = getSpringSettings(motorSettingsVa);
      ConstraintSettings constraintSettings = this.getConstraintSettings();
      return new SpringSettings(constraintSettings, springSettingsVa);
   }

   @Override
   public boolean isValid() {
      long settingsVa = this.va();
      return isValid(settingsVa);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native long createLimited(float var0, float var1, float var2, float var3);

   private static native long createUnlimited(float var0, float var1);

   private static native void free(long var0);

   private static native float getMaxForceLimit(long var0);

   private static native float getMaxTorqueLimit(long var0);

   private static native float getMinForceLimit(long var0);

   private static native float getMinTorqueLimit(long var0);

   private static native long getSpringSettings(long var0);

   private static native boolean isValid(long var0);

   private static native void setForceLimit(long var0, float var2);

   private static native void setForceLimits(long var0, float var2, float var3);

   private static native void setMaxForceLimit(long var0, float var2);

   private static native void setMaxTorqueLimit(long var0, float var2);

   private static native void setMinForceLimit(long var0, float var2);

   private static native void setMinTorqueLimit(long var0, float var2);

   private static native void setTorqueLimit(long var0, float var2);

   private static native void setTorqueLimits(long var0, float var2, float var3);
}
