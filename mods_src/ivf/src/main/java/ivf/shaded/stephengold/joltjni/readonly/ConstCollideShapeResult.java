package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstCollideShapeResult extends ConstJoltPhysicsObject {
   int getBodyId2();

   Vec3 getContactPointOn1();

   Vec3 getContactPointOn2();

   Vec3 getPenetrationAxis();

   float getPenetrationDepth();

   int getSubShapeId1();

   int getSubShapeId2();
}
