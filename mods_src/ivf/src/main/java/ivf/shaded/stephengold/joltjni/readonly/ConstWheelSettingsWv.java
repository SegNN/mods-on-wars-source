package ivf.shaded.stephengold.joltjni.readonly;

public interface ConstWheelSettingsWv extends ConstWheelSettings {
   float getAngularDamping();

   float getInertia();

   ConstLinearCurve getLateralFriction();

   ConstLinearCurve getLongitudinalFriction();

   float getMaxBrakeTorque();

   float getMaxHandBrakeTorque();

   float getMaxSteerAngle();
}
