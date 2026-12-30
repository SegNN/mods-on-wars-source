package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EActivation;
import ivf.shaded.stephengold.joltjni.readonly.ConstSkeletonPose;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.template.RefTarget;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public class Ragdoll extends NonCopyable implements RefTarget {
   private final PhysicsSystem system;

   Ragdoll(long ragdollVa, PhysicsSystem physicsSystem) {
      this.system = physicsSystem;
      long refVa = toRef(ragdollVa);
      Runnable freeingAction = () -> RagdollRef.freeWithSystem(refVa, physicsSystem);
      this.setVirtualAddress(ragdollVa, freeingAction);
   }

   public void addLinearVelocity(Vec3Arg deltaV) {
      this.addLinearVelocity(deltaV, true);
   }

   public void addLinearVelocity(Vec3Arg deltaV, boolean lockBodies) {
      long ragdollVa = this.va();
      float dx = deltaV.getX();
      float dy = deltaV.getY();
      float dz = deltaV.getZ();
      addLinearVelocity(ragdollVa, dx, dy, dz, lockBodies);
   }

   public void addToPhysicsSystem(EActivation activation) {
      long ragdollVa = this.va();
      int ordinal = activation.ordinal();
      addToPhysicsSystem(ragdollVa, ordinal);
   }

   public void driveToPoseUsingKinematics(ConstSkeletonPose pose, float time) {
      this.driveToPoseUsingKinematics(pose, time, true);
   }

   public void driveToPoseUsingKinematics(ConstSkeletonPose pose, float time, boolean lockBodies) {
      long ragdollVa = this.va();
      long poseVa = pose.targetVa();
      driveToPoseUsingKinematics(ragdollVa, poseVa, time, lockBodies);
   }

   public void driveToPoseUsingMotors(ConstSkeletonPose pose) {
      long ragdollVa = this.va();
      long poseVa = pose.targetVa();
      driveToPoseUsingMotors(ragdollVa, poseVa);
   }

   public void driveToPoseUsingMotors(ConstSkeletonPose prevPose, ConstSkeletonPose pose, float deltaTime) {
      long ragdollVa = this.va();
      long prevPoseVa = prevPose.targetVa();
      long poseVa = pose.targetVa();
      driveToPoseUsingMotorsPv(ragdollVa, prevPoseVa, poseVa, deltaTime);
   }

   public int getBodyCount() {
      long ragdollVa = this.va();
      return getBodyCount(ragdollVa);
   }

   public int[] getBodyIds() {
      long ragdollVa = this.va();
      int numBodies = getBodyCount(ragdollVa);
      int[] storeIds = new int[numBodies];
      getBodyIds(ragdollVa, storeIds);
      return storeIds;
   }

   public TwoBodyConstraint getConstraint(int constraintIndex) {
      long ragdollVa = this.va();
      long constraintVa = getConstraint(ragdollVa, constraintIndex);
      Constraint constraint = Constraint.newConstraint(constraintVa);
      return (TwoBodyConstraint)constraint;
   }

   public int getConstraintCount() {
      long ragdollVa = this.va();
      return getConstraintCount(ragdollVa);
   }

   public PhysicsSystem getPhysicsSystem() {
      return this.system;
   }

   public void getPose(RVec3 storeRootOffset, Mat44Array storeJointMatrices) {
      this.getPose(storeRootOffset, storeJointMatrices, true);
   }

   public void getPose(RVec3 storeRootOffset, Mat44Array storeJointMatrices, boolean lockBodies) {
      long ragdollVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      long storeMatsVa = storeJointMatrices.va();
      getPose(ragdollVa, storeDoubles, storeMatsVa, lockBodies);
      storeRootOffset.set(storeDoubles);
   }

   public void getPose(SkeletonPose storePose) {
      this.getPose(storePose, true);
   }

   public void getPose(SkeletonPose storePose, boolean lockBodies) {
      long ragdollVa = this.va();
      long poseVa = storePose.va();
      getPoseToObject(ragdollVa, poseVa, lockBodies);
   }

   public void getRootTransform(RVec3 storeLocation, Quat storeOrientation) {
      this.getRootTransform(storeLocation, storeOrientation, true);
   }

   public void getRootTransform(RVec3 storeLocation, Quat storeOrientation, boolean lockBodies) {
      long ragdollVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRootTransform(ragdollVa, storeDoubles, storeFloats, lockBodies);
      storeLocation.set(storeDoubles);
      storeOrientation.set(storeFloats);
   }

   public void removeFromPhysicsSystem() {
      long ragdollVa = this.va();
      removeFromPhysicsSystem(ragdollVa);
   }

   public void setPose(ConstSkeletonPose pose) {
      this.setPose(pose, true);
   }

   public void setPose(ConstSkeletonPose pose, boolean lockBodies) {
      long ragdollVa = this.va();
      long poseVa = pose.targetVa();
      setPose(ragdollVa, poseVa, lockBodies);
   }

   @Override
   public int getRefCount() {
      long ragdollVa = this.va();
      return getRefCount(ragdollVa);
   }

   @Override
   public void setEmbedded() {
      long ragdollVa = this.va();
      setEmbedded(ragdollVa);
   }

   public RagdollRef toRef() {
      long ragdollVa = this.va();
      long refVa = toRef(ragdollVa);
      return new RagdollRef(refVa, this);
   }

   static native void addLinearVelocity(long var0, float var2, float var3, float var4, boolean var5);

   static native void addToPhysicsSystem(long var0, int var2);

   static native void driveToPoseUsingKinematics(long var0, long var2, float var4, boolean var5);

   static native void driveToPoseUsingMotors(long var0, long var2);

   static native void driveToPoseUsingMotorsPv(long var0, long var2, long var4, float var6);

   static native int getBodyCount(long var0);

   static native void getBodyIds(long var0, int[] var2);

   static native long getConstraint(long var0, int var2);

   static native int getConstraintCount(long var0);

   static native void getPose(long var0, DoubleBuffer var2, long var3, boolean var5);

   static native void getPoseToObject(long var0, long var2, boolean var4);

   private static native int getRefCount(long var0);

   static native void getRootTransform(long var0, DoubleBuffer var2, FloatBuffer var3, boolean var4);

   static native void removeFromPhysicsSystem(long var0);

   private static native void setEmbedded(long var0);

   static native void setPose(long var0, long var2, boolean var4);

   private static native long toRef(long var0);
}
