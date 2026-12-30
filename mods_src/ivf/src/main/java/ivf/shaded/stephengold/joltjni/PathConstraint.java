package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EMotorState;
import ivf.shaded.stephengold.joltjni.readonly.ConstPathConstraintPath;

public class PathConstraint extends TwoBodyConstraint {
   PathConstraint(long constraintVa) {
      this.setVirtualAddressAsCoOwner(constraintVa);
   }

   public float getMaxFrictionForce() {
      long constraintVa = this.va();
      return getMaxFrictionForce(constraintVa);
   }

   public ConstPathConstraintPath getPath() {
      long constraintVa = this.va();
      long pathVa = getPath(constraintVa);
      return PathConstraintPath.newPath(pathVa);
   }

   public float getPathFraction() {
      long constraintVa = this.va();
      return getPathFraction(constraintVa);
   }

   public MotorSettings getPositionMotorSettings() {
      long constraintVa = this.va();
      long settingsVa = getPositionMotorSettings(constraintVa);
      return new MotorSettings(this, settingsVa);
   }

   public EMotorState getPositionMotorState() {
      long constraintVa = this.va();
      int ordinal = getPositionMotorState(constraintVa);
      return EMotorState.values()[ordinal];
   }

   public float getTargetPathFraction() {
      long constraintVa = this.va();
      return getTargetPathFraction(constraintVa);
   }

   public float getTargetVelocity() {
      long constraintVa = this.va();
      return getTargetVelocity(constraintVa);
   }

   public float getTotalLambdaMotor() {
      long constraintVa = this.va();
      return getTotalLambdaMotor(constraintVa);
   }

   public float getTotalLambdaPositionLimits() {
      long constraintVa = this.va();
      return getTotalLambdaPositionLimits(constraintVa);
   }

   public Vec3 getTotalLambdaRotation() {
      long constraintVa = this.va();
      float x = getTotalLambdaRotationX(constraintVa);
      float y = getTotalLambdaRotationY(constraintVa);
      float z = getTotalLambdaRotationZ(constraintVa);
      return new Vec3(x, y, z);
   }

   public void setMaxFrictionForce(float force) {
      long constraintVa = this.va();
      setMaxFrictionForce(constraintVa, force);
   }

   public void setPath(PathConstraintPath path, float amount) {
      long constraintVa = this.va();
      long pathVa = path.va();
      setPath(constraintVa, pathVa, amount);
   }

   public void setPositionMotorState(EMotorState state) {
      long constraintVa = this.va();
      int ordinal = state.ordinal();
      setPositionMotorState(constraintVa, ordinal);
   }

   public void setTargetPathFraction(float amount) {
      long constraintVa = this.va();
      setTargetPathFraction(constraintVa, amount);
   }

   public void setTargetVelocity(float speed) {
      long constraintVa = this.va();
      setTargetVelocity(constraintVa, speed);
   }

   private static native float getMaxFrictionForce(long var0);

   private static native long getPath(long var0);

   private static native float getPathFraction(long var0);

   private static native long getPositionMotorSettings(long var0);

   private static native int getPositionMotorState(long var0);

   private static native float getTargetPathFraction(long var0);

   private static native float getTargetVelocity(long var0);

   private static native float getTotalLambdaMotor(long var0);

   private static native float getTotalLambdaPositionLimits(long var0);

   private static native float getTotalLambdaRotationX(long var0);

   private static native float getTotalLambdaRotationY(long var0);

   private static native float getTotalLambdaRotationZ(long var0);

   private static native void setMaxFrictionForce(long var0, float var2);

   private static native void setPath(long var0, long var2, float var4);

   private static native void setPositionMotorState(long var0, int var2);

   private static native void setTargetPathFraction(long var0, float var2);

   private static native void setTargetVelocity(long var0, float var2);
}
