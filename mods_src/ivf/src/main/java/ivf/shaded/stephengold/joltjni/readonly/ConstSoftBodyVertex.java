package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Plane;
import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstSoftBodyVertex extends ConstJoltPhysicsObject {
   int getCollidingShapeIndex();

   Plane getCollisionPlane();

   float getInvMass();

   float getLargestPenetration();

   Vec3 getPosition();

   void getPosition(Vec3 var1);

   Vec3 getPreviousPosition();

   void getPreviousPosition(Vec3 var1);

   Vec3 getVelocity();

   void getVelocity(Vec3 var1);

   boolean hasContact();
}
