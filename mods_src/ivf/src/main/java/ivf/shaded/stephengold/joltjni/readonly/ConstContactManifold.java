package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.RVec3;
import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstContactManifold extends ConstJoltPhysicsObject {
   RVec3 getBaseOffset();

   float getPenetrationDepth();

   int getSubShapeId1();

   int getSubShapeId2();

   Vec3 getWorldSpaceNormal();
}
