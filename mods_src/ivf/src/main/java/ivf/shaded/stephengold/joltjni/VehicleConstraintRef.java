package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSubType;
import ivf.shaded.stephengold.joltjni.enumerate.EConstraintType;
import ivf.shaded.stephengold.joltjni.readonly.ConstVehicleConstraint;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.template.Ref;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public final class VehicleConstraintRef extends Ref implements ConstVehicleConstraint {
   public VehicleConstraintRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   VehicleConstraintRef(long refVa, VehicleConstraint constraint) {
      assert constraint != null;

      this.ptr = constraint;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public VehicleController getController() {
      VehicleConstraint target = (VehicleConstraint)this.ptr;
      return target.getController();
   }

   public void overrideGravity(float ax, float ay, float az) {
      long constraintVa = this.targetVa();
      VehicleConstraint.overrideGravity(constraintVa, ax, ay, az);
   }

   public void overrideGravity(Vec3Arg acceleration) {
      float ax = acceleration.getX();
      float ay = acceleration.getY();
      float az = acceleration.getZ();
      this.overrideGravity(ax, ay, az);
   }

   public void resetGravityOverride() {
      long constraintVa = this.targetVa();
      VehicleConstraint.resetGravityOverride(constraintVa);
   }

   @Override
   public int countAntiRollBars() {
      long constraintVa = this.targetVa();
      return VehicleConstraint.countAntiRollBars(constraintVa);
   }

   @Override
   public int countWheels() {
      long constraintVa = this.targetVa();
      return VehicleConstraint.countWheels(constraintVa);
   }

   public VehicleAntiRollBar getAntiRollBar(int barIndex) {
      long constraintVa = this.targetVa();
      long barVa = VehicleConstraint.getAntiRollBar(constraintVa, barIndex);
      return new VehicleAntiRollBar(this, barVa);
   }

   @Override
   public int getConstraintPriority() {
      long constraintVa = this.targetVa();
      return Constraint.getConstraintPriority(constraintVa);
   }

   @Override
   public ConstraintSettingsRef getConstraintSettings() {
      long constraintVa = this.targetVa();
      long settingsRefVa = Constraint.getConstraintSettings(constraintVa);
      long settingsVa = ConstraintSettingsRef.getPtr(settingsRefVa);
      ConstraintSettings settings = ConstraintSettings.newConstraintSettings(settingsVa);
      return new ConstraintSettingsRef(settingsRefVa, settings);
   }

   @Override
   public boolean getEnabled() {
      long constraintVa = this.targetVa();
      return Constraint.getEnabled(constraintVa);
   }

   @Override
   public Vec3 getGravityOverride() {
      long constraintVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      VehicleConstraint.getGravityOverride(constraintVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getGravityOverride(Vec3 storeResult) {
      long constraintVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      VehicleConstraint.getGravityOverride(constraintVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getLocalForward() {
      long constraintVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      VehicleConstraint.getLocalForward(constraintVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getLocalForward(Vec3 storeResult) {
      long constraintVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      VehicleConstraint.getLocalForward(constraintVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getLocalUp() {
      long constraintVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      VehicleConstraint.getLocalUp(constraintVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getLocalUp(Vec3 storeResult) {
      long constraintVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      VehicleConstraint.getLocalUp(constraintVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public float getMaxPitchRollAngle() {
      long constraintVa = this.targetVa();
      return VehicleConstraint.getMaxPitchRollAngle(constraintVa);
   }

   @Override
   public int getNumPositionStepsOverride() {
      long constraintVa = this.targetVa();
      return Constraint.getNumPositionStepsOverride(constraintVa);
   }

   @Override
   public int getNumStepsBetweenCollisionTestActive() {
      long constraintVa = this.targetVa();
      return VehicleConstraint.getNumStepsBetweenCollisionTestActive(constraintVa);
   }

   @Override
   public int getNumStepsBetweenCollisionTestInactive() {
      long constraintVa = this.targetVa();
      return VehicleConstraint.getNumStepsBetweenCollisionTestInactive(constraintVa);
   }

   @Override
   public int getNumVelocityStepsOverride() {
      long constraintVa = this.targetVa();
      return Constraint.getNumVelocityStepsOverride(constraintVa);
   }

   @Override
   public EConstraintSubType getSubType() {
      long constraintVa = this.targetVa();
      int ordinal = Constraint.getSubType(constraintVa);
      return EConstraintSubType.values()[ordinal];
   }

   @Override
   public EConstraintType getType() {
      long constraintVa = this.targetVa();
      int ordinal = Constraint.getType(constraintVa);
      return EConstraintType.values()[ordinal];
   }

   public Wheel getWheel(int wheelIndex) {
      long constraintVa = this.targetVa();
      long wheelVa = VehicleConstraint.getWheel(constraintVa, wheelIndex);
      int ordinal = Constraint.getControllerType(constraintVa);
      return Wheel.newWheel(wheelVa, ordinal, this);
   }

   @Override
   public void getWheelLocalBasis(Wheel wheel, Vec3 storeForward, Vec3 storeUp, Vec3 storeRight) {
      long constraintVa = this.targetVa();
      long wheelVa = wheel.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      VehicleConstraint.getWheelLocalBasis(constraintVa, wheelVa, storeFloats);
      storeForward.set(storeFloats);
      storeUp.set(storeFloats, 3);
      storeRight.set(storeFloats, 6);
   }

   @Override
   public void getWheelPositionAndRotation(int wheelIndex, Vec3Arg right, Vec3Arg up, RVec3 storePosition, Quat storeRotation) {
      long constraintVa = this.targetVa();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      right.copyTo(storeFloats);
      up.copyTo(storeFloats, 3);
      VehicleConstraint.getWheelWorldTransformComponents(constraintVa, wheelIndex, storeDoubles, storeFloats);
      storePosition.set(storeDoubles);
      storeRotation.set(storeFloats);
   }

   @Override
   public RMat44 getWheelWorldTransform(int wheelIndex, Vec3Arg right, Vec3Arg up) {
      long constraintVa = this.targetVa();
      float rx = right.getX();
      float ry = right.getY();
      float rz = right.getZ();
      float ux = up.getX();
      float uy = up.getY();
      float uz = up.getZ();
      long matrixVa = VehicleConstraint.getWheelWorldTransform(constraintVa, wheelIndex, rx, ry, rz, ux, uy, uz);
      return new RMat44(matrixVa, true);
   }

   @Override
   public Vec3 getWorldUp() {
      long constraintVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      VehicleConstraint.getWorldUp(constraintVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getWorldUp(Vec3 storeResult) {
      long constraintVa = this.targetVa();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      VehicleConstraint.getWorldUp(constraintVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public boolean isActive() {
      long constraintVa = this.targetVa();
      return Constraint.isActive(constraintVa);
   }

   @Override
   public boolean isGravityOverridden() {
      long constraintVa = this.targetVa();
      return VehicleConstraint.isGravityOverridden(constraintVa);
   }

   @Override
   public void saveState(StateRecorder recorder) {
      long constraintVa = this.targetVa();
      long recorderVa = recorder.va();
      Constraint.saveState(constraintVa, recorderVa);
   }

   public VehicleConstraint getPtr() {
      return (VehicleConstraint)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public VehicleConstraintRef toRef() {
      VehicleConstraintRef result;
      if (this.ptr == null) {
         result = new VehicleConstraintRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         VehicleConstraint constraint = (VehicleConstraint)this.ptr;
         result = new VehicleConstraintRef(copyVa, constraint);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native long getPtr(long var0);
}
