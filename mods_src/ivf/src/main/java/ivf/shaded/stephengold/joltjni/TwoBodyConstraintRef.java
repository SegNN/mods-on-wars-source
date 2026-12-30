package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSubType;
import ivf.shaded.stephengold.joltjni.enumerate.EConstraintType;
import ivf.shaded.stephengold.joltjni.readonly.ConstTwoBodyConstraint;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.template.Ref;
import java.nio.DoubleBuffer;

public final class TwoBodyConstraintRef extends Ref implements ConstTwoBodyConstraint {
   public TwoBodyConstraintRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   TwoBodyConstraintRef(long refVa, TwoBodyConstraint constraint) {
      assert constraint != null;

      this.ptr = constraint;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public void notifyShapeChanged(int bodyId, Vec3Arg deltaCom) {
      long constraintVa = this.targetVa();
      float dx = deltaCom.getX();
      float dy = deltaCom.getY();
      float dz = deltaCom.getZ();
      Constraint.notifyShapeChanged(constraintVa, bodyId, dx, dy, dz);
   }

   @Override
   public Body getBody1() {
      long constraintVa = this.targetVa();
      long bodyVa = TwoBodyConstraint.getBody1(constraintVa);
      return new Body(bodyVa);
   }

   @Override
   public void getBody1PivotLocation(DoubleBuffer storeResult) {
      long constraintVa = this.targetVa();
      TwoBodyConstraint.getBody1PivotLocation(constraintVa, storeResult);
   }

   @Override
   public void getBody1PivotLocation(RVec3 storeResult) {
      long constraintVa = this.targetVa();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      TwoBodyConstraint.getBody1PivotLocation(constraintVa, storeDoubles);
      storeResult.set(storeDoubles);
   }

   @Override
   public Body getBody2() {
      long constraintVa = this.targetVa();
      long bodyVa = TwoBodyConstraint.getBody2(constraintVa);
      return new Body(bodyVa);
   }

   @Override
   public void getBody2PivotLocation(DoubleBuffer storeResult) {
      long constraintVa = this.targetVa();
      TwoBodyConstraint.getBody2PivotLocation(constraintVa, storeResult);
   }

   @Override
   public void getBody2PivotLocation(RVec3 storeResult) {
      long constraintVa = this.targetVa();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      TwoBodyConstraint.getBody2PivotLocation(constraintVa, storeDoubles);
      storeResult.set(storeDoubles);
   }

   @Override
   public Mat44 getConstraintToBody1Matrix() {
      long constraintVa = this.targetVa();
      long matrixVa = TwoBodyConstraint.getConstraintToBody1Matrix(constraintVa);
      return new Mat44(matrixVa, true);
   }

   @Override
   public Mat44 getConstraintToBody2Matrix() {
      long constraintVa = this.targetVa();
      long matrixVa = TwoBodyConstraint.getConstraintToBody2Matrix(constraintVa);
      return new Mat44(matrixVa, true);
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
      long targetVa = ConstraintSettingsRef.getPtr(settingsRefVa);
      ConstraintSettings target = ConstraintSettings.newConstraintSettings(targetVa);
      return new ConstraintSettingsRef(settingsRefVa, target);
   }

   @Override
   public boolean getEnabled() {
      long constraintVa = this.targetVa();
      return Constraint.getEnabled(constraintVa);
   }

   @Override
   public int getNumPositionStepsOverride() {
      long constraintVa = this.targetVa();
      return Constraint.getNumPositionStepsOverride(constraintVa);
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

   @Override
   public boolean isActive() {
      long constraintVa = this.targetVa();
      return Constraint.isActive(constraintVa);
   }

   @Override
   public void saveState(StateRecorder recorder) {
      long constraintVa = this.targetVa();
      long recorderVa = recorder.va();
      Constraint.saveState(constraintVa, recorderVa);
   }

   public TwoBodyConstraint getPtr() {
      return (TwoBodyConstraint)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public TwoBodyConstraintRef toRef() {
      TwoBodyConstraintRef result;
      if (this.ptr == null) {
         result = new TwoBodyConstraintRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         TwoBodyConstraint constraint = (TwoBodyConstraint)this.ptr;
         result = new TwoBodyConstraintRef(copyVa, constraint);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native long getPtr(long var0);
}
