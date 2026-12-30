package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstVehicleConstraintSettings extends ConstConstraintSettings {
   ConstVehicleAntiRollBar getAntiRollBar(int var1);

   ConstVehicleControllerSettings getController();

   Vec3 getForward();

   void getForward(Vec3 var1);

   float getMaxPitchRollAngle();

   int getNumAntiRollBars();

   int getNumWheels();

   Vec3 getUp();

   void getUp(Vec3 var1);

   ConstWheelSettings getWheel(int var1);

   ConstWheelSettings[] getWheels();
}
