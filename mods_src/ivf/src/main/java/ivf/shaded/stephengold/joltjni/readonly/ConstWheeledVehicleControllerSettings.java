package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.VehicleDifferentialSettings;
import ivf.shaded.stephengold.joltjni.VehicleEngineSettings;
import ivf.shaded.stephengold.joltjni.VehicleTransmissionSettings;

public interface ConstWheeledVehicleControllerSettings extends ConstVehicleControllerSettings {
   VehicleDifferentialSettings getDifferential(int var1);

   float getDifferentialLimitedSlipRatio();

   VehicleEngineSettings getEngine();

   int getNumDifferentials();

   VehicleTransmissionSettings getTransmission();
}
