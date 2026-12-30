package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.VehicleEngineSettings;
import ivf.shaded.stephengold.joltjni.VehicleTrackSettings;
import ivf.shaded.stephengold.joltjni.VehicleTransmissionSettings;

public interface ConstTrackedVehicleControllerSettings extends ConstVehicleControllerSettings {
   VehicleEngineSettings getEngine();

   int getNumTracks();

   VehicleTrackSettings getTrack(int var1);

   VehicleTransmissionSettings getTransmission();
}
