package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstLinearCurve;
import ivf.shaded.stephengold.joltjni.readonly.ConstVehicleEngineSettings;

public class VehicleEngineSettings extends JoltPhysicsObject implements ConstVehicleEngineSettings {
   public VehicleEngineSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddress(settingsVa, () -> free(settingsVa));
   }

   VehicleEngineSettings(JoltPhysicsObject container, long settingsVa) {
      super(container, settingsVa);
   }

   public VehicleEngineSettings(ConstVehicleEngineSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public void restoreBinaryState(StreamIn stream) {
      long settingsVa = this.va();
      long streamVa = stream.va();
      restoreBinaryState(settingsVa, streamVa);
   }

   public void set(ConstVehicleEngineSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setAngularDamping(float damping) {
      long settingsVa = this.va();
      setAngularDamping(settingsVa, damping);
   }

   public void setInertia(float inertia) {
      long settingsVa = this.va();
      setInertia(settingsVa, inertia);
   }

   public void setMaxRpm(float rpm) {
      long settingsVa = this.va();
      setMaxRpm(settingsVa, rpm);
   }

   public void setMaxTorque(float torque) {
      long settingsVa = this.va();
      setMaxTorque(settingsVa, torque);
   }

   public void setMinRpm(float rpm) {
      long settingsVa = this.va();
      setMinRpm(settingsVa, rpm);
   }

   public void setNormalizedTorque(ConstLinearCurve curve) {
      long settingsVa = this.va();
      long curveVa = curve.targetVa();
      setNormalizedTorque(settingsVa, curveVa);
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

   @Override
   public float getMaxRpm() {
      long settingsVa = this.va();
      return getMaxRpm(settingsVa);
   }

   @Override
   public float getMaxTorque() {
      long settingsVa = this.va();
      return getMaxTorque(settingsVa);
   }

   @Override
   public float getMinRpm() {
      long settingsVa = this.va();
      return getMinRpm(settingsVa);
   }

   public LinearCurve getNormalizedTorque() {
      long settingsVa = this.va();
      long curveVa = getNormalizedTorque(settingsVa);
      return new LinearCurve(this, curveVa);
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long settingsVa = this.va();
      long streamVa = stream.va();
      saveBinaryState(settingsVa, streamVa);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native float getAngularDamping(long var0);

   private static native float getInertia(long var0);

   private static native float getMaxRpm(long var0);

   private static native float getMaxTorque(long var0);

   private static native float getMinRpm(long var0);

   private static native long getNormalizedTorque(long var0);

   private static native void restoreBinaryState(long var0, long var2);

   private static native void saveBinaryState(long var0, long var2);

   private static native void setAngularDamping(long var0, float var2);

   private static native void setInertia(long var0, float var2);

   private static native void setMaxRpm(long var0, float var2);

   private static native void setMaxTorque(long var0, float var2);

   private static native void setMinRpm(long var0, float var2);

   private static native void setNormalizedTorque(long var0, long var2);
}
