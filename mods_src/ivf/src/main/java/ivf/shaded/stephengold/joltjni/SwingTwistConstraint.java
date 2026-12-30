package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EMotorState;
import ivf.shaded.stephengold.joltjni.readonly.QuatArg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class SwingTwistConstraint extends TwoBodyConstraint {
   SwingTwistConstraint(long constraintVa) {
      this.setVirtualAddressAsCoOwner(constraintVa);
   }

   public MotorSettings getSwingMotorSettings() {
      long constraintVa = this.va();
      long settingsVa = getSwingMotorSettings(constraintVa);
      return new MotorSettings(this, settingsVa);
   }

   public EMotorState getSwingMotorState() {
      long constraintVa = this.va();
      int ordinal = getSwingMotorState(constraintVa);
      return EMotorState.values()[ordinal];
   }

   public Vec3 getTargetAngularVelocityCs() {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getTargetAngularVelocityCs(constraintVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public Quat getTargetOrientationCs() {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getTargetOrientationCs(constraintVa, storeFloats);
      return new Quat(storeFloats);
   }

   public MotorSettings getTwistMotorSettings() {
      long constraintVa = this.va();
      long settingsVa = getTwistMotorSettings(constraintVa);
      return new MotorSettings(this, settingsVa);
   }

   public EMotorState getTwistMotorState() {
      long constraintVa = this.va();
      int ordinal = getTwistMotorState(constraintVa);
      return EMotorState.values()[ordinal];
   }

   public void setMaxFrictionTorque(float torque) {
      long settingsVa = this.va();
      setMaxFrictionTorque(settingsVa, torque);
   }

   public void setNormalHalfConeAngle(float angle) {
      long settingsVa = this.va();
      setNormalHalfConeAngle(settingsVa, angle);
   }

   public void setPlaneHalfConeAngle(float angle) {
      long settingsVa = this.va();
      setPlaneHalfConeAngle(settingsVa, angle);
   }

   public void setSwingMotorState(EMotorState motorState) {
      long settingsVa = this.va();
      int ordinal = motorState.ordinal();
      setSwingMotorState(settingsVa, ordinal);
   }

   public void setTwistMaxAngle(float angle) {
      long settingsVa = this.va();
      setTwistMaxAngle(settingsVa, angle);
   }

   public void setTwistMinAngle(float angle) {
      long settingsVa = this.va();
      setTwistMinAngle(settingsVa, angle);
   }

   public void setTwistMotorState(EMotorState motorState) {
      long settingsVa = this.va();
      int ordinal = motorState.ordinal();
      setTwistMotorState(settingsVa, ordinal);
   }

   public void setTargetAngularVelocityCs(Vec3Arg omega) {
      long settingsVa = this.va();
      float wx = omega.getX();
      float wy = omega.getY();
      float wz = omega.getZ();
      setTargetAngularVelocityCs(settingsVa, wx, wy, wz);
   }

   public void setTargetOrientationCs(QuatArg orientation) {
      long settingsVa = this.va();
      float qw = orientation.getW();
      float qx = orientation.getX();
      float qy = orientation.getY();
      float qz = orientation.getZ();
      setTargetOrientationCs(settingsVa, qx, qy, qz, qw);
   }

   private static native long getSwingMotorSettings(long var0);

   private static native int getSwingMotorState(long var0);

   private static native void getTargetAngularVelocityCs(long var0, FloatBuffer var2);

   private static native void getTargetOrientationCs(long var0, FloatBuffer var2);

   private static native long getTwistMotorSettings(long var0);

   private static native int getTwistMotorState(long var0);

   private static native void setMaxFrictionTorque(long var0, float var2);

   private static native void setNormalHalfConeAngle(long var0, float var2);

   private static native void setPlaneHalfConeAngle(long var0, float var2);

   private static native void setSwingMotorState(long var0, int var2);

   private static native void setTwistMaxAngle(long var0, float var2);

   private static native void setTwistMinAngle(long var0, float var2);

   private static native void setTwistMotorState(long var0, int var2);

   private static native void setTargetAngularVelocityCs(long var0, float var2, float var3, float var4);

   private static native void setTargetOrientationCs(long var0, float var2, float var3, float var4, float var5);
}
