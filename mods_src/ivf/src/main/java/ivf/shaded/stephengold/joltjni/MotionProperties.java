package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EMotionQuality;
import ivf.shaded.stephengold.joltjni.readonly.ConstMassProperties;
import ivf.shaded.stephengold.joltjni.readonly.ConstMotionProperties;
import ivf.shaded.stephengold.joltjni.readonly.QuatArg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class MotionProperties extends JoltPhysicsObject implements ConstMotionProperties {
   public MotionProperties() {
      long propertiesVa = createDefault();
      this.setVirtualAddress(propertiesVa, () -> free(propertiesVa));
   }

   MotionProperties(boolean dummy) {
   }

   public MotionProperties(ConstMotionProperties original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   MotionProperties(JoltPhysicsObject container, long propertiesVa) {
      super(container, propertiesVa);
   }

   public void moveKinematic(Vec3Arg offset, QuatArg rotation, float deltaTime) {
      long propertiesVa = this.va();
      float dx = offset.getX();
      float dy = offset.getY();
      float dz = offset.getZ();
      float qw = rotation.getW();
      float qx = rotation.getX();
      float qy = rotation.getY();
      float qz = rotation.getZ();
      moveKinematic(propertiesVa, dx, dy, dz, qx, qy, qz, qw, deltaTime);
   }

   public void resetForce() {
      long propertiesVa = this.va();
      resetForce(propertiesVa);
   }

   public void resetTorque() {
      long propertiesVa = this.va();
      resetTorque(propertiesVa);
   }

   public void set(ConstMotionProperties source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setAngularDamping(float damping) {
      long propertiesVa = this.va();
      setAngularDamping(propertiesVa, damping);
   }

   public void setAngularVelocity(float wx, float wy, float wz) {
      long propertiesVa = this.va();
      setAngularVelocity(propertiesVa, wx, wy, wz);
   }

   public void setAngularVelocity(Vec3Arg omega) {
      long propertiesVa = this.va();
      float wx = omega.getX();
      float wy = omega.getY();
      float wz = omega.getZ();
      setAngularVelocity(propertiesVa, wx, wy, wz);
   }

   public void setGravityFactor(float factor) {
      long propertiesVa = this.va();
      setGravityFactor(propertiesVa, factor);
   }

   public void setInverseInertia(float dx, float dy, float dz, float rx, float ry, float rz, float rw) {
      long propertiesVa = this.va();
      setInverseInertia(propertiesVa, dx, dy, dz, rx, ry, rz, rw);
   }

   public void setInverseInertia(Vec3Arg diagonal, QuatArg rotation) {
      long propertiesVa = this.va();
      float dx = diagonal.getX();
      float dy = diagonal.getY();
      float dz = diagonal.getZ();
      float rw = rotation.getW();
      float rx = rotation.getX();
      float ry = rotation.getY();
      float rz = rotation.getZ();
      setInverseInertia(propertiesVa, dx, dy, dz, rx, ry, rz, rw);
   }

   public void setInverseMass(float inverseMass) {
      long propertiesVa = this.va();
      setInverseMass(propertiesVa, inverseMass);
   }

   public void setLinearDamping(float damping) {
      long propertiesVa = this.va();
      setLinearDamping(propertiesVa, damping);
   }

   public void setLinearVelocity(float vx, float vy, float vz) {
      long propertiesVa = this.va();
      setLinearVelocity(propertiesVa, vx, vy, vz);
   }

   public void setLinearVelocity(Vec3Arg velocity) {
      long propertiesVa = this.va();
      float vx = velocity.getX();
      float vy = velocity.getY();
      float vz = velocity.getZ();
      setLinearVelocity(propertiesVa, vx, vy, vz);
   }

   public void setMassProperties(int allowedDofs, ConstMassProperties massProperties) {
      long propertiesVa = this.va();
      long massPropsVa = massProperties.targetVa();
      setMassProperties(propertiesVa, allowedDofs, massPropsVa);
   }

   public void setMaxAngularVelocity(float maxSpeed) {
      long propertiesVa = this.va();
      setMaxAngularVelocity(propertiesVa, maxSpeed);
   }

   public void setMaxLinearVelocity(float maxSpeed) {
      long propertiesVa = this.va();
      setMaxLinearVelocity(propertiesVa, maxSpeed);
   }

   public void setNumPositionStepsOverride(int numIterations) {
      long propertiesVa = this.va();
      setNumPositionStepsOverride(propertiesVa, numIterations);
   }

   public void setNumVelocityStepsOverride(int numIterations) {
      long propertiesVa = this.va();
      setNumVelocityStepsOverride(propertiesVa, numIterations);
   }

   @Override
   public Vec3 getAccumulatedForce() {
      long propertiesVa = this.va();
      float x = getAccumulatedForceX(propertiesVa);
      float y = getAccumulatedForceY(propertiesVa);
      float z = getAccumulatedForceZ(propertiesVa);
      return new Vec3(x, y, z);
   }

   @Override
   public void getAccumulatedForce(Vec3 storeResult) {
      long propertiesVa = this.va();
      float x = getAccumulatedForceX(propertiesVa);
      float y = getAccumulatedForceY(propertiesVa);
      float z = getAccumulatedForceZ(propertiesVa);
      storeResult.set(x, y, z);
   }

   @Override
   public Vec3 getAccumulatedTorque() {
      long propertiesVa = this.va();
      float x = getAccumulatedTorqueX(propertiesVa);
      float y = getAccumulatedTorqueY(propertiesVa);
      float z = getAccumulatedTorqueZ(propertiesVa);
      return new Vec3(x, y, z);
   }

   @Override
   public void getAccumulatedTorque(Vec3 storeResult) {
      long propertiesVa = this.va();
      float x = getAccumulatedTorqueX(propertiesVa);
      float y = getAccumulatedTorqueY(propertiesVa);
      float z = getAccumulatedTorqueZ(propertiesVa);
      storeResult.set(x, y, z);
   }

   @Override
   public int getAllowedDofs() {
      long propertiesVa = this.va();
      return getAllowedDofs(propertiesVa);
   }

   @Override
   public boolean getAllowSleeping() {
      long propertiesVa = this.va();
      return getAllowSleeping(propertiesVa);
   }

   @Override
   public float getAngularDamping() {
      long propertiesVa = this.va();
      return getAngularDamping(propertiesVa);
   }

   @Override
   public UVec4 getAngularDofsMask() {
      long propertiesVa = this.va();
      int dofs = getAllowedDofs(propertiesVa);
      UVec4 result = new UVec4();
      if ((dofs & 8) != 0) {
         result.setX(-1);
      }

      if ((dofs & 16) != 0) {
         result.setY(-1);
      }

      if ((dofs & 32) != 0) {
         result.setZ(-1);
      }

      return result;
   }

   @Override
   public Vec3 getAngularVelocity() {
      long propertiesVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAngularVelocity(propertiesVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getAngularVelocity(Vec3 storeResult) {
      long propertiesVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getAngularVelocity(propertiesVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public float getGravityFactor() {
      long propertiesVa = this.va();
      return getGravityFactor(propertiesVa);
   }

   @Override
   public Quat getInertiaRotation() {
      long propertiesVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getInertiaRotation(propertiesVa, storeFloats);
      return new Quat(storeFloats);
   }

   @Override
   public void getInertiaRotation(Quat storeResult) {
      long propertiesVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getInertiaRotation(propertiesVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getInverseInertiaDiagonal() {
      long propertiesVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getInverseInertiaDiagonal(propertiesVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getInverseInertiaDiagonal(Vec3 storeResult) {
      long propertiesVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getInverseInertiaDiagonal(propertiesVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public float getInverseMass() {
      long propertiesVa = this.va();
      return getInverseMass(propertiesVa);
   }

   @Override
   public float getInverseMassUnchecked() {
      long propertiesVa = this.va();
      return getInverseMassUnchecked(propertiesVa);
   }

   @Override
   public float getLinearDamping() {
      long propertiesVa = this.va();
      return getLinearDamping(propertiesVa);
   }

   @Override
   public Vec3 getLinearVelocity() {
      long propertiesVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLinearVelocity(propertiesVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getLinearVelocity(Vec3 storeResult) {
      long propertiesVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLinearVelocity(propertiesVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Mat44 getLocalSpaceInverseInertia() {
      long propertiesVa = this.va();
      long matrixVa = getLocalSpaceInverseInertia(propertiesVa);
      return new Mat44(matrixVa, true);
   }

   @Override
   public float getMaxAngularVelocity() {
      long propertiesVa = this.va();
      return getMaxAngularVelocity(propertiesVa);
   }

   @Override
   public float getMaxLinearVelocity() {
      long propertiesVa = this.va();
      return getMaxLinearVelocity(propertiesVa);
   }

   @Override
   public EMotionQuality getMotionQuality() {
      long propertiesVa = this.va();
      int ordinal = getMotionQuality(propertiesVa);
      return EMotionQuality.values()[ordinal];
   }

   @Override
   public int getNumPositionStepsOverride() {
      long propertiesVa = this.va();
      return getNumPositionStepsOverride(propertiesVa);
   }

   @Override
   public int getNumVelocityStepsOverride() {
      long propertiesVa = this.va();
      return getNumVelocityStepsOverride(propertiesVa);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native float getAccumulatedForceX(long var0);

   private static native float getAccumulatedForceY(long var0);

   private static native float getAccumulatedForceZ(long var0);

   private static native float getAccumulatedTorqueX(long var0);

   private static native float getAccumulatedTorqueY(long var0);

   private static native float getAccumulatedTorqueZ(long var0);

   private static native int getAllowedDofs(long var0);

   private static native boolean getAllowSleeping(long var0);

   private static native float getAngularDamping(long var0);

   private static native void getAngularVelocity(long var0, FloatBuffer var2);

   private static native float getGravityFactor(long var0);

   private static native void getInertiaRotation(long var0, FloatBuffer var2);

   private static native void getInverseInertiaDiagonal(long var0, FloatBuffer var2);

   private static native float getInverseMass(long var0);

   private static native float getInverseMassUnchecked(long var0);

   private static native float getLinearDamping(long var0);

   private static native void getLinearVelocity(long var0, FloatBuffer var2);

   private static native long getLocalSpaceInverseInertia(long var0);

   private static native float getMaxAngularVelocity(long var0);

   private static native float getMaxLinearVelocity(long var0);

   private static native int getMotionQuality(long var0);

   private static native int getNumPositionStepsOverride(long var0);

   private static native int getNumVelocityStepsOverride(long var0);

   private static native void moveKinematic(long var0, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9);

   private static native void resetForce(long var0);

   private static native void resetTorque(long var0);

   private static native void setAngularDamping(long var0, float var2);

   private static native void setAngularVelocity(long var0, float var2, float var3, float var4);

   private static native void setGravityFactor(long var0, float var2);

   private static native void setInverseInertia(long var0, float var2, float var3, float var4, float var5, float var6, float var7, float var8);

   private static native void setInverseMass(long var0, float var2);

   private static native void setLinearDamping(long var0, float var2);

   private static native void setLinearVelocity(long var0, float var2, float var3, float var4);

   private static native void setMassProperties(long var0, int var2, long var3);

   private static native void setMaxAngularVelocity(long var0, float var2);

   private static native void setMaxLinearVelocity(long var0, float var2);

   private static native void setNumPositionStepsOverride(long var0, int var2);

   private static native void setNumVelocityStepsOverride(long var0, int var2);
}
