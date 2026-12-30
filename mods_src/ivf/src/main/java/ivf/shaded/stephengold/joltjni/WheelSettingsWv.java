package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstLinearCurve;
import ivf.shaded.stephengold.joltjni.readonly.ConstWheelSettingsWv;

public class WheelSettingsWv extends WheelSettings implements ConstWheelSettingsWv {
   public WheelSettingsWv() {
      long settingsVa = createDefault();
      long refVa = toRef(settingsVa);
      Runnable freeingAction = () -> WheelSettingsWvRef.free(refVa);
      this.setVirtualAddress(settingsVa, freeingAction);
   }

   public WheelSettingsWv(ConstWheelSettingsWv original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      long refVa = toRef(copyVa);
      Runnable freeingAction = () -> WheelSettingsWvRef.free(refVa);
      this.setVirtualAddress(copyVa, freeingAction);
   }

   WheelSettingsWv(long settingsVa) {
      long refVa = toRef(settingsVa);
      Runnable freeingAction = () -> WheelSettingsWvRef.free(refVa);
      this.setVirtualAddress(settingsVa, freeingAction);
   }

   public void set(ConstWheelSettingsWv source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setAngularDamping(float damping) {
      long settingsVa = this.va();
      setAngularDamping(settingsVa, damping);
   }

   public void setInertia(float moment) {
      long settingsVa = this.va();
      setInertia(settingsVa, moment);
   }

   public void setLateralFriction(ConstLinearCurve curve) {
      long settingsVa = this.va();
      long curveVa = curve.targetVa();
      setLateralFriction(settingsVa, curveVa);
   }

   public void setLongitudinalFriction(ConstLinearCurve curve) {
      long settingsVa = this.va();
      long curveVa = curve.targetVa();
      setLongitudinalFriction(settingsVa, curveVa);
   }

   public void setMaxBrakeTorque(float torque) {
      long settingsVa = this.va();
      setMaxBrakeTorque(settingsVa, torque);
   }

   public void setMaxHandBrakeTorque(float torque) {
      long settingsVa = this.va();
      setMaxHandBrakeTorque(settingsVa, torque);
   }

   public void setMaxSteerAngle(float angle) {
      long settingsVa = this.va();
      setMaxSteerAngle(settingsVa, angle);
   }

   @Override
   public float getAngularDamping() {
      long settingsVa = this.va();
      return getAngularDamping(settingsVa);
   }

   @Override
   public float getInertia() {
      long settingsVa = this.va();
      return getInertia(settingsVa);
   }

   public LinearCurve getLateralFriction() {
      long settingsVa = this.va();
      long curveVa = getLateralFriction(settingsVa);
      return new LinearCurve(this, curveVa);
   }

   public LinearCurve getLongitudinalFriction() {
      long settingsVa = this.va();
      long curveVa = getLongitudinalFriction(settingsVa);
      return new LinearCurve(this, curveVa);
   }

   @Override
   public float getMaxBrakeTorque() {
      long settingsVa = this.va();
      return getMaxBrakeTorque(settingsVa);
   }

   @Override
   public float getMaxHandBrakeTorque() {
      long settingsVa = this.va();
      return getMaxHandBrakeTorque(settingsVa);
   }

   @Override
   public float getMaxSteerAngle() {
      long settingsVa = this.va();
      return getMaxSteerAngle(settingsVa);
   }

   @Override
   public int getRefCount() {
      long settingsVa = this.va();
      return getRefCount(settingsVa);
   }

   @Override
   public void setEmbedded() {
      long settingsVa = this.va();
      setEmbedded(settingsVa);
   }

   public WheelSettingsWvRef toRef() {
      long settingsVa = this.va();
      long refVa = toRef(settingsVa);
      return new WheelSettingsWvRef(refVa, this);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   static native float getAngularDamping(long var0);

   static native float getInertia(long var0);

   static native long getLateralFriction(long var0);

   static native long getLongitudinalFriction(long var0);

   static native float getMaxBrakeTorque(long var0);

   static native float getMaxHandBrakeTorque(long var0);

   static native float getMaxSteerAngle(long var0);

   private static native int getRefCount(long var0);

   static native void setAngularDamping(long var0, float var2);

   static native void setInertia(long var0, float var2);

   private static native void setEmbedded(long var0);

   static native void setLateralFriction(long var0, long var2);

   static native void setLongitudinalFriction(long var0, long var2);

   static native void setMaxBrakeTorque(long var0, float var2);

   static native void setMaxHandBrakeTorque(long var0, float var2);

   static native void setMaxSteerAngle(long var0, float var2);

   private static native long toRef(long var0);
}
