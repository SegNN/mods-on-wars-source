package ivf.shaded.stephengold.joltjni.readonly;

public interface ConstMotorcycleControllerSettings extends ConstWheeledVehicleControllerSettings {
   float getLeanSmoothingFactor();

   float getLeanSpringConstant();

   float getLeanSpringDamping();

   float getLeanSpringIntegrationCoefficient();

   float getLeanSpringIntegrationCoefficientDecay();

   float getMaxLeanAngle();
}
