package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Ref;

public final class TwoBodyConstraintSettingsRef extends Ref {
   public TwoBodyConstraintSettingsRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   TwoBodyConstraintSettingsRef(long refVa, TwoBodyConstraintSettings settings) {
      assert settings != null;

      this.ptr = settings;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   public TwoBodyConstraint create(Body rigidBody1, Body rigidBody2) {
      long settingsVa = this.targetVa();
      long body1Va = rigidBody1.va();

      assert !Body.isSoftBody(body1Va) : "body1 must be a rigid body.";

      long body2Va = rigidBody2.va();

      assert !Body.isSoftBody(body2Va) : "body2 must be a rigid body.";

      long constraintVa = TwoBodyConstraintSettings.createConstraint(settingsVa, body1Va, body2Va);
      return (TwoBodyConstraint)Constraint.newConstraint(constraintVa);
   }

   void updatePtr() {
      long refVa = this.va();
      long targetVa = getPtr(refVa);
      this.ptr = TwoBodyConstraintSettings.newConstraintSettings(targetVa);
   }

   public TwoBodyConstraintSettings getPtr() {
      return (TwoBodyConstraintSettings)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public TwoBodyConstraintSettingsRef toRef() {
      TwoBodyConstraintSettingsRef result;
      if (this.ptr == null) {
         result = new TwoBodyConstraintSettingsRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         TwoBodyConstraintSettings settings = (TwoBodyConstraintSettings)this.ptr;
         result = new TwoBodyConstraintSettingsRef(copyVa, settings);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native long getPtr(long var0);
}
