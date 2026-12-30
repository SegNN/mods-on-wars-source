package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Vec3;
import ivf.shaded.stephengold.joltjni.enumerate.EActiveEdgeMode;
import ivf.shaded.stephengold.joltjni.enumerate.ECollectFacesMode;

public interface ConstCollideSettingsBase extends ConstJoltPhysicsObject {
   EActiveEdgeMode getActiveEdgeMode();

   Vec3 getActiveEdgeMovementDirection();

   ECollectFacesMode getCollectFacesMode();

   float getCollisionTolerance();

   float getPenetrationTolerance();
}
