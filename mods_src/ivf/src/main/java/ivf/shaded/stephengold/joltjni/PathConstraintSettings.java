package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSubType;
import ivf.shaded.stephengold.joltjni.enumerate.EPathRotationConstraintType;
import ivf.shaded.stephengold.joltjni.readonly.ConstPathConstraintPath;
import ivf.shaded.stephengold.joltjni.readonly.QuatArg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class PathConstraintSettings extends TwoBodyConstraintSettings {
   public PathConstraintSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.Path);
   }

   PathConstraintSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EConstraintSubType.Path);
   }

   public PathConstraintSettings(PathConstraintSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EConstraintSubType.Path);
   }

   public float getMaxFrictionForce() {
      long settingsVa = this.va();
      return getMaxFrictionForce(settingsVa);
   }

   public ConstPathConstraintPath getPath() {
      long settingsVa = this.va();
      long pathVa = getPath(settingsVa);
      return PathConstraintPath.newPath(pathVa);
   }

   public float getPathFraction() {
      long settingsVa = this.va();
      return getPathFraction(settingsVa);
   }

   public Vec3 getPathPosition() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPathPosition(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getPathPosition(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPathPosition(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public Quat getPathRotation() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPathRotation(settingsVa, storeFloats);
      return new Quat(storeFloats);
   }

   public void getPathRotation(Quat storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPathRotation(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public MotorSettings getPositionMotorSettings() {
      long constraintSettingsVa = this.va();
      long motorSettingsVa = getPositionMotorSettings(constraintSettingsVa);
      return new MotorSettings(this, motorSettingsVa);
   }

   public EPathRotationConstraintType getRotationConstraintType() {
      long settingsVa = this.va();
      int ordinal = getRotationConstraintType(settingsVa);
      return EPathRotationConstraintType.values()[ordinal];
   }

   public void set(PathConstraintSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public void setMaxFrictionForce(float force) {
      long settingsVa = this.va();
      setMaxFrictionForce(settingsVa, force);
   }

   public void setPath(ConstPathConstraintPath path) {
      long settingsVa = this.va();
      long pathVa = path == null ? 0L : path.targetVaOrZero();
      setPath(settingsVa, pathVa);
   }

   public void setPathFraction(float amount) {
      long settingsVa = this.va();
      setPathFraction(settingsVa, amount);
   }

   public void setPathPosition(float x, float y, float z) {
      long settingsVa = this.va();
      setPathPosition(settingsVa, x, y, z);
   }

   public void setPathPosition(Vec3Arg location) {
      long settingsVa = this.va();
      float locX = location.getX();
      float locY = location.getY();
      float locZ = location.getZ();
      setPathPosition(settingsVa, locX, locY, locZ);
   }

   public void setPathRotation(float qx, float qy, float qz, float qw) {
      long settingsVa = this.va();
      setPathRotation(settingsVa, qx, qy, qz, qw);
   }

   public void setPathRotation(QuatArg orientation) {
      long settingsVa = this.va();
      float qw = orientation.getW();
      float qx = orientation.getX();
      float qy = orientation.getY();
      float qz = orientation.getZ();
      setPathRotation(settingsVa, qx, qy, qz, qw);
   }

   public void setPositionMotorSettings(MotorSettings motorSettings) {
      long constraintSettingsVa = this.va();
      long motorSettingsVa = motorSettings.va();
      setPositionMotorSettings(constraintSettingsVa, motorSettingsVa);
   }

   public void setRotationConstraintType(EPathRotationConstraintType type) {
      long settingsVa = this.va();
      int ordinal = type.ordinal();
      setRotationConstraintType(settingsVa, ordinal);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native float getMaxFrictionForce(long var0);

   private static native long getPath(long var0);

   private static native float getPathFraction(long var0);

   private static native void getPathPosition(long var0, FloatBuffer var2);

   private static native void getPathRotation(long var0, FloatBuffer var2);

   private static native long getPositionMotorSettings(long var0);

   private static native int getRotationConstraintType(long var0);

   private static native void setMaxFrictionForce(long var0, float var2);

   private static native void setPath(long var0, long var2);

   private static native void setPathFraction(long var0, float var2);

   private static native void setPathPosition(long var0, float var2, float var3, float var4);

   private static native void setPathRotation(long var0, float var2, float var3, float var4, float var5);

   private static native void setPositionMotorSettings(long var0, long var2);

   private static native void setRotationConstraintType(long var0, int var2);
}
