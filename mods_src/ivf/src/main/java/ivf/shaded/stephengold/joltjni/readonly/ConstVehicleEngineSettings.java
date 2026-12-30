package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.StreamOut;

public interface ConstVehicleEngineSettings extends ConstJoltPhysicsObject {
   float getAngularDamping();

   float getInertia();

   float getMaxRpm();

   float getMaxTorque();

   float getMinRpm();

   ConstLinearCurve getNormalizedTorque();

   void saveBinaryState(StreamOut var1);
}
