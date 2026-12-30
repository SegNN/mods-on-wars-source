package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.StreamOut;
import ivf.shaded.stephengold.joltjni.enumerate.ETransmissionMode;

public interface ConstVehicleTransmissionSettings extends ConstJoltPhysicsObject {
   float getClutchReleaseTime();

   float getClutchStrength();

   float[] getGearRatios();

   ETransmissionMode getMode();

   float[] getReverseGearRatios();

   float getShiftDownRpm();

   float getShiftUpRpm();

   float getSwitchLatency();

   float getSwitchTime();

   void saveBinaryState(StreamOut var1);
}
