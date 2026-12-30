package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSubType;
import ivf.shaded.stephengold.joltjni.enumerate.EConstraintType;
import ivf.shaded.stephengold.joltjni.readonly.ConstConstraint;
import ivf.shaded.stephengold.joltjni.template.Ref;

public final class ConstraintRef extends Ref implements ConstConstraint {
   public ConstraintRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   ConstraintRef(long refVa) {
      assert getPtr(refVa) == 0L;

      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   ConstraintRef(long refVa, Constraint constraint) {
      assert constraint != null;

      this.ptr = constraint;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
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

   public Constraint getPtr() {
      return (Constraint)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public ConstraintRef toRef() {
      ConstraintRef result;
      if (this.ptr == null) {
         result = new ConstraintRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         Constraint constraint = (Constraint)this.ptr;
         result = new ConstraintRef(copyVa, constraint);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   static native long getPtr(long var0);
}
