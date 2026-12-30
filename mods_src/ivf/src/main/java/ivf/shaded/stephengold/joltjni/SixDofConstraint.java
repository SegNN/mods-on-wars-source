package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EAxis;
import ivf.shaded.stephengold.joltjni.enumerate.EMotorState;
import ivf.shaded.stephengold.joltjni.readonly.ConstSpringSettings;
import ivf.shaded.stephengold.joltjni.readonly.QuatArg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class SixDofConstraint extends TwoBodyConstraint {
   SixDofConstraint(long constraintVa) {
      this.setVirtualAddressAsCoOwner(constraintVa);
   }

   public float getLimitsMax(EAxis dof) {
      long constraintVa = this.va();
      int dofIndex = dof.ordinal();
      return getLimitsMax(constraintVa, dofIndex);
   }

   public float getLimitsMin(EAxis dof) {
      long constraintVa = this.va();
      int dofOrdinal = dof.ordinal();
      return getLimitsMin(constraintVa, dofOrdinal);
   }

   public ConstSpringSettings getLimitsSpringSettings(EAxis dof) {
      long constraintVa = this.va();
      int dofOrdinal = dof.ordinal();
      long settingsVa = getLimitsSpringSettings(constraintVa, dofOrdinal);
      ConstSpringSettings result = new SpringSettings(this, settingsVa);
      return result;
   }

   public float getMaxFriction(EAxis dof) {
      long constraintVa = this.va();
      int dofIndex = dof.ordinal();
      return getMaxFriction(constraintVa, dofIndex);
   }

   public MotorSettings getMotorSettings(EAxis dof) {
      long constraintVa = this.va();
      int dofIndex = dof.ordinal();
      long settingsVa = getMotorSettings(constraintVa, dofIndex);
      return new MotorSettings(this, settingsVa);
   }

   public EMotorState getMotorState(EAxis dof) {
      long constraintVa = this.va();
      int dofIndex = dof.ordinal();
      int stateOrdinal = getMotorState(constraintVa, dofIndex);
      return EMotorState.values()[stateOrdinal];
   }

   public Quat getRotationInConstraintSpace() {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotationInConstraintSpace(constraintVa, storeFloats);
      return new Quat(storeFloats);
   }

   public void getRotationInConstraintSpace(Quat storeResult) {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotationInConstraintSpace(constraintVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public Vec3 getRotationLimitsMax() {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotationLimitsMax(constraintVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getRotationLimitsMax(Vec3 storeResult) {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotationLimitsMax(constraintVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public Vec3 getRotationLimitsMin() {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotationLimitsMin(constraintVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getRotationLimitsMin(Vec3 storeResult) {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotationLimitsMin(constraintVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public Vec3 getTargetAngularVelocityCs() {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getTargetAngularVelocityCs(constraintVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getTargetAngularVelocityCs(Vec3 storeResult) {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getTargetAngularVelocityCs(constraintVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public Vec3 getTargetPositionCs() {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getTargetPositionCs(constraintVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getTargetPositionCs(Vec3 storeResult) {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getTargetPositionCs(constraintVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public Quat getTargetOrientationCs() {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getTargetOrientationCs(constraintVa, storeFloats);
      return new Quat(storeFloats);
   }

   public void getTargetOrientationCs(Quat storeResult) {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getTargetOrientationCs(constraintVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public Vec3 getTargetVelocityCs() {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getTargetVelocityCs(constraintVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getTargetVelocityCs(Vec3 storeResult) {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getTargetVelocityCs(constraintVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public Vec3 getTranslationLimitsMax() {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getTranslationLimitsMax(constraintVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getTranslationLimitsMax(Vec3 storeResult) {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getTranslationLimitsMax(constraintVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public Vec3 getTranslationLimitsMin() {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getTranslationLimitsMin(constraintVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public void getTranslationLimitsMin(Vec3 storeResult) {
      long constraintVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getTranslationLimitsMin(constraintVa, storeFloats);
      storeResult.set(storeFloats);
   }

   public boolean isFixedAxis(EAxis dof) {
      long constraintVa = this.va();
      int dofIndex = dof.ordinal();
      return isFixedAxis(constraintVa, dofIndex);
   }

   public boolean isFreeAxis(EAxis dof) {
      long constraintVa = this.va();
      int dofIndex = dof.ordinal();
      return isFreeAxis(constraintVa, dofIndex);
   }

   public void setLimitsSpringSettings(EAxis dof, ConstSpringSettings springSettings) {
      long constraintVa = this.va();
      int dofIndex = dof.ordinal();
      long settingsVa = springSettings.targetVa();
      setLimitsSpringSettings(constraintVa, dofIndex, settingsVa);
   }

   public void setMaxFriction(EAxis dof, float friction) {
      long constraintVa = this.va();
      int dofIndex = dof.ordinal();
      setMaxFriction(constraintVa, dofIndex, friction);
   }

   public void setMotorState(EAxis dof, EMotorState state) {
      long constraintVa = this.va();
      int dofIndex = dof.ordinal();
      int stateOrdinal = state.ordinal();
      setMotorState(constraintVa, dofIndex, stateOrdinal);
   }

   public void setRotationLimits(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
      long constraintVa = this.va();
      setRotationLimits(constraintVa, minX, minY, minZ, maxX, maxY, maxZ);
   }

   public void setRotationLimits(Vec3Arg min, Vec3Arg max) {
      long constraintVa = this.va();
      float minX = min.getX();
      float minY = min.getY();
      float minZ = min.getZ();
      float maxX = max.getX();
      float maxY = max.getY();
      float maxZ = max.getZ();
      setRotationLimits(constraintVa, minX, minY, minZ, maxX, maxY, maxZ);
   }

   public void setTargetVelocityCs(float vx, float vy, float vz) {
      long constraintVa = this.va();
      setTargetVelocityCs(constraintVa, vx, vy, vz);
   }

   public void setTargetVelocityCs(Vec3Arg velocity) {
      long constraintVa = this.va();
      float vx = velocity.getX();
      float vy = velocity.getY();
      float vz = velocity.getZ();
      setTargetVelocityCs(constraintVa, vx, vy, vz);
   }

   public void setTargetAngularVelocityCs(float wx, float wy, float wz) {
      long constraintVa = this.va();
      setTargetAngularVelocityCs(constraintVa, wx, wy, wz);
   }

   public void setTargetAngularVelocityCs(Vec3Arg omega) {
      long constraintVa = this.va();
      float wx = omega.getX();
      float wy = omega.getY();
      float wz = omega.getZ();
      setTargetAngularVelocityCs(constraintVa, wx, wy, wz);
   }

   public void setTargetPositionCs(float x, float y, float z) {
      long constraintVa = this.va();
      setTargetPositionCs(constraintVa, x, y, z);
   }

   public void setTargetPositionCs(Vec3Arg offsets) {
      long constraintVa = this.va();
      float x = offsets.getX();
      float y = offsets.getY();
      float z = offsets.getZ();
      setTargetPositionCs(constraintVa, x, y, z);
   }

   public void setTargetOrientationBs(float qx, float qy, float qz, float qw) {
      long constraintVa = this.va();
      setTargetOrientationBs(constraintVa, qx, qy, qz, qw);
   }

   public void setTargetOrientationBs(QuatArg orientation) {
      long constraintVa = this.va();
      float qw = orientation.getW();
      float qx = orientation.getX();
      float qy = orientation.getY();
      float qz = orientation.getZ();
      setTargetOrientationBs(constraintVa, qx, qy, qz, qw);
   }

   public void setTargetOrientationCs(float qx, float qy, float qz, float qw) {
      long constraintVa = this.va();
      setTargetOrientationCs(constraintVa, qx, qy, qz, qw);
   }

   public void setTargetOrientationCs(QuatArg orientation) {
      long constraintVa = this.va();
      float qw = orientation.getW();
      float qx = orientation.getX();
      float qy = orientation.getY();
      float qz = orientation.getZ();
      setTargetOrientationCs(constraintVa, qx, qy, qz, qw);
   }

   public void setTranslationLimits(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
      long constraintVa = this.va();
      setTranslationLimits(constraintVa, minX, minY, minZ, maxX, maxY, maxZ);
   }

   public void setTranslationLimits(Vec3Arg min, Vec3Arg max) {
      long constraintVa = this.va();
      float minX = min.getX();
      float minY = min.getY();
      float minZ = min.getZ();
      float maxX = max.getX();
      float maxY = max.getY();
      float maxZ = max.getZ();
      setTranslationLimits(constraintVa, minX, minY, minZ, maxX, maxY, maxZ);
   }

   private static native float getLimitsMax(long var0, int var2);

   private static native float getLimitsMin(long var0, int var2);

   private static native long getLimitsSpringSettings(long var0, int var2);

   private static native float getMaxFriction(long var0, int var2);

   private static native long getMotorSettings(long var0, int var2);

   private static native int getMotorState(long var0, int var2);

   private static native void getRotationInConstraintSpace(long var0, FloatBuffer var2);

   private static native void getRotationLimitsMax(long var0, FloatBuffer var2);

   private static native void getRotationLimitsMin(long var0, FloatBuffer var2);

   private static native void getTargetAngularVelocityCs(long var0, FloatBuffer var2);

   private static native void getTargetPositionCs(long var0, FloatBuffer var2);

   private static native void getTargetOrientationCs(long var0, FloatBuffer var2);

   private static native void getTargetVelocityCs(long var0, FloatBuffer var2);

   private static native void getTranslationLimitsMax(long var0, FloatBuffer var2);

   private static native void getTranslationLimitsMin(long var0, FloatBuffer var2);

   private static native boolean isFixedAxis(long var0, int var2);

   private static native boolean isFreeAxis(long var0, int var2);

   private static native void setLimitsSpringSettings(long var0, int var2, long var3);

   private static native void setMaxFriction(long var0, int var2, float var3);

   private static native void setMotorState(long var0, int var2, int var3);

   private static native void setRotationLimits(long var0, float var2, float var3, float var4, float var5, float var6, float var7);

   private static native void setTargetAngularVelocityCs(long var0, float var2, float var3, float var4);

   private static native void setTargetPositionCs(long var0, float var2, float var3, float var4);

   private static native void setTargetOrientationBs(long var0, float var2, float var3, float var4, float var5);

   private static native void setTargetOrientationCs(long var0, float var2, float var3, float var4, float var5);

   private static native void setTargetVelocityCs(long var0, float var2, float var3, float var4);

   private static native void setTranslationLimits(long var0, float var2, float var3, float var4, float var5, float var6, float var7);
}
