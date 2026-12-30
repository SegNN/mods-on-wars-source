package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.StreamOut;

public interface ConstVehicleAntiRollBar extends ConstJoltPhysicsObject {
   int getLeftWheel();

   int getRightWheel();

   float getStiffness();

   void saveBinaryState(StreamOut var1);
}
