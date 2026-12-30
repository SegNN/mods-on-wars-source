package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstExtendedUpdateSettings extends ConstJoltPhysicsObject {
   Vec3 getStickToFloorStepDown();

   float getWalkStairsCosAngleForwardContact();

   float getWalkStairsMinStepForward();

   float getWalkStairsStepForwardTest();

   Vec3 getWalkStairsStepUp();
}
