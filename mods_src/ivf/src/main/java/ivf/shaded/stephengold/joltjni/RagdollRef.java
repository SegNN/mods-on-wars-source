package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EActivation;
import ivf.shaded.stephengold.joltjni.readonly.ConstSkeletonPose;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.template.Ref;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public final class RagdollRef extends Ref {
   public RagdollRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   RagdollRef(long refVa, Ragdoll ragdoll) {
      this.ptr = ragdoll;
      PhysicsSystem physicsSystem = ragdoll.getPhysicsSystem();
      Runnable freeingAction = () -> freeWithSystem(refVa, physicsSystem);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public void addLinearVelocity(Vec3Arg deltaV) {
      this.addLinearVelocity(deltaV, true);
   }

   public void addLinearVelocity(Vec3Arg deltaV, boolean lockBodies) {
      long ragdollVa = this.targetVa();
      float dx = deltaV.getX();
      float dy = deltaV.getY();
      float dz = deltaV.getZ();
      Ragdoll.addLinearVelocity(ragdollVa, dx, dy, dz, lockBodies);
   }

   public void addToPhysicsSystem(EActivation activation) {
      long ragdollVa = this.targetVa();
      int ordinal = activation.ordinal();
      Ragdoll.addToPhysicsSystem(ragdollVa, ordinal);
   }

   public void driveToPoseUsingKinematics(ConstSkeletonPose pose, float time) {
      this.driveToPoseUsingKinematics(pose, time, true);
   }

   public void driveToPoseUsingKinematics(ConstSkeletonPose pose, float time, boolean lockBodies) {
      long ragdollVa = this.targetVa();
      long poseVa = pose.targetVa();
      Ragdoll.driveToPoseUsingKinematics(ragdollVa, poseVa, time, lockBodies);
   }

   public void driveToPoseUsingMotors(ConstSkeletonPose pose) {
      long ragdollVa = this.targetVa();
      long poseVa = pose.targetVa();
      Ragdoll.driveToPoseUsingMotors(ragdollVa, poseVa);
   }

   public void driveToPoseUsingMotors(ConstSkeletonPose prevPose, ConstSkeletonPose pose, float deltaTime) {
      long ragdollVa = this.targetVa();
      long prevPoseVa = prevPose.targetVa();
      long poseVa = pose.targetVa();
      Ragdoll.driveToPoseUsingMotorsPv(ragdollVa, prevPoseVa, poseVa, deltaTime);
   }

   public int getBodyCount() {
      long ragdollVa = this.targetVa();
      return Ragdoll.getBodyCount(ragdollVa);
   }

   public int[] getBodyIds() {
      long ragdollVa = this.targetVa();
      int numBodies = Ragdoll.getBodyCount(ragdollVa);
      int[] storeIds = new int[numBodies];
      Ragdoll.getBodyIds(ragdollVa, storeIds);
      return storeIds;
   }

   public TwoBodyConstraint getConstraint(int constraintIndex) {
      long ragdollVa = this.targetVa();
      long constraintVa = Ragdoll.getConstraint(ragdollVa, constraintIndex);
      Constraint constraint = Constraint.newConstraint(constraintVa);
      return (TwoBodyConstraint)constraint;
   }

   public int getConstraintCount() {
      long ragdollVa = this.targetVa();
      return Ragdoll.getConstraintCount(ragdollVa);
   }

   public void getPose(RVec3 storeRootOffset, Mat44Array storeJointMatrices) {
      this.getPose(storeRootOffset, storeJointMatrices, true);
   }

   public void getPose(RVec3 storeRootOffset, Mat44Array storeJointMatrices, boolean lockBodies) {
      long ragdollVa = this.targetVa();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      long storeMatsVa = storeJointMatrices.va();
      Ragdoll.getPose(ragdollVa, storeDoubles, storeMatsVa, lockBodies);
      storeRootOffset.set(storeDoubles);
   }

   public void getPose(SkeletonPose storePose) {
      this.getPose(storePose, true);
   }

   public void getPose(SkeletonPose storePose, boolean lockBodies) {
      long ragdollVa = this.targetVa();
      long poseVa = storePose.va();
      Ragdoll.getPoseToObject(ragdollVa, poseVa, lockBodies);
   }

   public void getRootTransform(RVec3 storeLocation, Quat storeOrientation) {
      this.getRootTransform(storeLocation, storeOrientation, true);
   }

   public void getRootTransform(RVec3 storeLocation, Quat storeOrientation, boolean lockBodies) {
      long ragdollVa = this.targetVa();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      Ragdoll.getRootTransform(ragdollVa, storeDoubles, storeFloats, lockBodies);
      storeLocation.set(storeDoubles);
      storeOrientation.set(storeFloats);
   }

   public void removeFromPhysicsSystem() {
      long ragdollVa = this.targetVa();
      Ragdoll.removeFromPhysicsSystem(ragdollVa);
   }

   public void setPose(ConstSkeletonPose pose) {
      this.setPose(pose, true);
   }

   public void setPose(ConstSkeletonPose pose, boolean lockBodies) {
      long ragdollVa = this.targetVa();
      long poseVa = pose.targetVa();
      Ragdoll.setPose(ragdollVa, poseVa, lockBodies);
   }

   public Ragdoll getPtr() {
      return (Ragdoll)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public RagdollRef toRef() {
      RagdollRef result;
      if (this.ptr == null) {
         result = new RagdollRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         Ragdoll ragdoll = (Ragdoll)this.ptr;
         result = new RagdollRef(copyVa, ragdoll);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   static native void freeWithSystem(long var0, PhysicsSystem var2);

   private static native long getPtr(long var0);
}
