package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Plane;
import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstCharacterBaseSettings extends ConstJoltPhysicsObject {
   boolean getEnhancedInternalEdgeRemoval();

   float getMaxSlopeAngle();

   int getRefCount();

   ConstShape getShape();

   Plane getSupportingVolume();

   void getSupportingVolume(Plane var1);

   Vec3 getUp();

   void getUp(Vec3 var1);
}
