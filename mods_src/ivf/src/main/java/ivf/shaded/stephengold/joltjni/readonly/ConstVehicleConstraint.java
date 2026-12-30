package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Quat;
import ivf.shaded.stephengold.joltjni.RMat44;
import ivf.shaded.stephengold.joltjni.RVec3;
import ivf.shaded.stephengold.joltjni.Vec3;
import ivf.shaded.stephengold.joltjni.Wheel;

public interface ConstVehicleConstraint extends ConstConstraint {
   int countAntiRollBars();

   int countWheels();

   ConstVehicleAntiRollBar getAntiRollBar(int var1);

   Vec3 getGravityOverride();

   void getGravityOverride(Vec3 var1);

   Vec3 getLocalForward();

   void getLocalForward(Vec3 var1);

   Vec3 getLocalUp();

   void getLocalUp(Vec3 var1);

   float getMaxPitchRollAngle();

   int getNumStepsBetweenCollisionTestActive();

   int getNumStepsBetweenCollisionTestInactive();

   ConstWheel getWheel(int var1);

   void getWheelLocalBasis(Wheel var1, Vec3 var2, Vec3 var3, Vec3 var4);

   void getWheelPositionAndRotation(int var1, Vec3Arg var2, Vec3Arg var3, RVec3 var4, Quat var5);

   RMat44 getWheelWorldTransform(int var1, Vec3Arg var2, Vec3Arg var3);

   Vec3 getWorldUp();

   void getWorldUp(Vec3 var1);

   boolean isGravityOverridden();
}
