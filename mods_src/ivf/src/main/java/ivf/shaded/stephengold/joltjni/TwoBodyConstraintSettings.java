package ivf.shaded.stephengold.joltjni;

public abstract class TwoBodyConstraintSettings extends ConstraintSettings {
   TwoBodyConstraintSettings() {
   }

   public TwoBodyConstraint create(Body rigidBody1, Body rigidBody2) {
      long settingsVa = this.va();
      long body1Va = rigidBody1.va();

      assert !Body.isSoftBody(body1Va) : "body1 must be a rigid body.";

      long body2Va = rigidBody2.va();

      assert !Body.isSoftBody(body2Va) : "body2 must be a rigid body.";

      long constraintVa = createConstraint(settingsVa, body1Va, body2Va);
      return (TwoBodyConstraint)Constraint.newConstraint(constraintVa);
   }

   public TwoBodyConstraintSettingsRef toRef() {
      long settingsVa = this.va();
      long refVa = toRef(settingsVa);
      return new TwoBodyConstraintSettingsRef(refVa, this);
   }

   static native long createConstraint(long var0, long var2, long var4);

   private static native long toRef(long var0);
}
