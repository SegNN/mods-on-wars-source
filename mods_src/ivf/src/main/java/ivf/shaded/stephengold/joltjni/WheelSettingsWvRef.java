package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstLinearCurve;
import ivf.shaded.stephengold.joltjni.readonly.ConstWheelSettingsWv;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.template.Ref;
import java.nio.FloatBuffer;

public final class WheelSettingsWvRef extends Ref implements ConstWheelSettingsWv {
   public WheelSettingsWvRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   WheelSettingsWvRef(long refVa, WheelSettingsWv settings) {
      assert settings != null;

      this.ptr = settings;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public void setAngularDamping(float damping) {
      long settingsVa = this.targetVa();
      WheelSettingsWv.setAngularDamping(settingsVa, damping);
   }

   public WheelSettingsWvRef setEnableSuspensionForcePoint(boolean enable) {
      long settingsVa = this.targetVa();
      WheelSettings.setEnableSuspensionForcePoint(settingsVa, enable);
      return this;
   }

   public void setInertia(float moment) {
      long settingsVa = this.targetVa();
      WheelSettingsWv.setInertia(settingsVa, moment);
   }

   public void setLateralFriction(ConstLinearCurve curve) {
      long settingsVa = this.targetVa();
      long curveVa = curve.targetVa();
      WheelSettingsWv.setLateralFriction(settingsVa, curveVa);
   }

   public void setLongitudinalFriction(ConstLinearCurve curve) {
      long settingsVa = this.targetVa();
      long curveVa = curve.targetVa();
      WheelSettingsWv.setLongitudinalFriction(settingsVa, curveVa);
   }

   public WheelSettingsWvRef setMaxBrakeTorque(float torque) {
      long settingsVa = this.targetVa();
      WheelSettingsWv.setMaxBrakeTorque(settingsVa, torque);
      return this;
   }

   public WheelSettingsWvRef setMaxHandBrakeTorque(float torque) {
      long settingsVa = this.targetVa();
      WheelSettingsWv.setMaxHandBrakeTorque(settingsVa, torque);
      return this;
   }

   public WheelSettingsWvRef setMaxSteerAngle(float angle) {
      long settingsVa = this.targetVa();
      WheelSettingsWv.setMaxSteerAngle(settingsVa, angle);
      return this;
   }

   public WheelSettingsWvRef setPosition(Vec3Arg position) {
      long settingsVa = this.targetVa();
      float x = position.getX();
      float y = position.getY();
      float z = position.getZ();
      WheelSettings.setPosition(settingsVa, x, y, z);
      return this;
   }

   public WheelSettingsWvRef setRadius(float radius) {
      long settingsVa = this.targetVa();
      WheelSettings.setRadius(settingsVa, radius);
      return this;
   }

   public WheelSettingsWvRef setSteeringAxis(Vec3Arg direction) {
      long settingsVa = this.targetVa();
      float dx = direction.getX();
      float dy = direction.getY();
      float dz = direction.getZ();
      WheelSettings.setSteeringAxis(settingsVa, dx, dy, dz);
      return this;
   }

   public WheelSettingsWvRef setSuspensionDirection(Vec3Arg direction) {
      long settingsVa = this.targetVa();
      float dx = direction.getX();
      float dy = direction.getY();
      float dz = direction.getZ();
      WheelSettings.setSuspensionDirection(settingsVa, dx, dy, dz);
      return this;
   }

   public WheelSettingsWvRef setSuspensionForcePoint(Vec3Arg location) {
      long settingsVa = this.targetVa();
      float x = location.getX();
      float y = location.getY();
      float z = location.getZ();
      WheelSettings.setSuspensionForcePoint(settingsVa, x, y, z);
      return this;
   }

   public WheelSettingsWvRef setSuspensionMaxLength(float length) {
      long settingsVa = this.targetVa();
      WheelSettings.setSuspensionMaxLength(settingsVa, length);
      return this;
   }

   public WheelSettingsWvRef setSuspensionMinLength(float length) {
      long settingsVa = this.targetVa();
      WheelSettings.setSuspensionMinLength(settingsVa, length);
      return this;
   }

   public WheelSettingsWvRef setSuspensionPreloadLength(float length) {
      long settingsVa = this.targetVa();
      WheelSettings.setSuspensionPreloadLength(settingsVa, length);
      return this;
   }

   public WheelSettingsWvRef setWheelForward(Vec3Arg direction) {
      long settingsVa = this.targetVa();
      float dx = direction.getX();
      float dy = direction.getY();
      float dz = direction.getZ();
      WheelSettings.setWheelForward(settingsVa, dx, dy, dz);
      return this;
   }

   public WheelSettingsWvRef setWheelUp(Vec3Arg direction) {
      long settingsVa = this.targetVa();
      float dx = direction.getX();
      float dy = direction.getY();
      float dz = direction.getZ();
      WheelSettings.setWheelUp(settingsVa, dx, dy, dz);
      return this;
   }

   public WheelSettingsWvRef setWidth(float width) {
      long settingsVa = this.targetVa();
      WheelSettings.setWidth(settingsVa, width);
      return this;
   }

   @Override
   public float getAngularDamping() {
      long settingsVa = this.targetVa();
      return WheelSettingsWv.getAngularDamping(settingsVa);
   }

   @Override
   public boolean getEnableSuspensionForcePoint() {
      long settingsVa = this.targetVa();
      return WheelSettings.getEnableSuspensionForcePoint(settingsVa);
   }

   @Override
   public float getInertia() {
      long settingsVa = this.targetVa();
      return WheelSettingsWv.getInertia(settingsVa);
   }

   public LinearCurve getLateralFriction() {
      long settingsVa = this.targetVa();
      long curveVa = WheelSettingsWv.getLateralFriction(settingsVa);
      return new LinearCurve(this, curveVa);
   }

   public LinearCurve getLongitudinalFriction() {
      long settingsVa = this.targetVa();
      long curveVa = WheelSettingsWv.getLongitudinalFriction(settingsVa);
      return new LinearCurve(this, curveVa);
   }

   @Override
   public float getMaxBrakeTorque() {
      long settingsVa = this.targetVa();
      return WheelSettingsWv.getMaxBrakeTorque(settingsVa);
   }

   @Override
   public float getMaxHandBrakeTorque() {
      long settingsVa = this.targetVa();
      return WheelSettingsWv.getMaxHandBrakeTorque(settingsVa);
   }

   @Override
   public float getMaxSteerAngle() {
      long settingsVa = this.targetVa();
      return WheelSettingsWv.getMaxSteerAngle(settingsVa);
   }

   @Override
   public Vec3 getPosition() {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      WheelSettings.getPosition(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getPosition(Vec3 storeResult) {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      WheelSettings.getPosition(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public float getRadius() {
      long settingsVa = this.targetVa();
      return WheelSettings.getRadius(settingsVa);
   }

   @Override
   public Rtti getRtti() {
      long jpoVa = this.targetVa();
      long resultVa = SerializableObject.getRtti(jpoVa);
      return new Rtti(resultVa);
   }

   @Override
   public Vec3 getSteeringAxis() {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      WheelSettings.getSteeringAxis(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getSteeringAxis(Vec3 storeResult) {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      WheelSettings.getSteeringAxis(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getSuspensionDirection() {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      WheelSettings.getSuspensionDirection(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getSuspensionDirection(Vec3 storeResult) {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      WheelSettings.getSuspensionDirection(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getSuspensionForcePoint() {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      WheelSettings.getSuspensionForcePoint(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getSuspensionForcePoint(Vec3 storeResult) {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      WheelSettings.getSuspensionForcePoint(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public float getSuspensionMaxLength() {
      long settingsVa = this.targetVa();
      return WheelSettings.getSuspensionMaxLength(settingsVa);
   }

   @Override
   public float getSuspensionMinLength() {
      long settingsVa = this.targetVa();
      return WheelSettings.getSuspensionMinLength(settingsVa);
   }

   @Override
   public float getSuspensionPreloadLength() {
      long settingsVa = this.targetVa();
      return WheelSettings.getSuspensionPreloadLength(settingsVa);
   }

   public SpringSettings getSuspensionSpring() {
      long wheelSettingsVa = this.targetVa();
      long springSettingsVa = WheelSettings.getSuspensionSpring(wheelSettingsVa);
      return new SpringSettings(this, springSettingsVa);
   }

   @Override
   public Vec3 getWheelForward() {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      WheelSettings.getWheelForward(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getWheelForward(Vec3 storeResult) {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      WheelSettings.getWheelForward(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getWheelUp() {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      WheelSettings.getWheelUp(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getWheelUp(Vec3 storeResult) {
      long settingsVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      WheelSettings.getWheelUp(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public float getWidth() {
      long settingsVa = this.targetVa();
      return WheelSettings.getWidth(settingsVa);
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long settingsVa = this.targetVa();
      long streamVa = stream.va();
      WheelSettings.saveBinaryState(settingsVa, streamVa);
   }

   public WheelSettingsWv getPtr() {
      return (WheelSettingsWv)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public WheelSettingsWvRef toRef() {
      WheelSettingsWvRef result;
      if (this.ptr == null) {
         result = new WheelSettingsWvRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         WheelSettingsWv settings = (WheelSettingsWv)this.ptr;
         result = new WheelSettingsWvRef(copyVa, settings);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   private static native long getPtr(long var0);
}
