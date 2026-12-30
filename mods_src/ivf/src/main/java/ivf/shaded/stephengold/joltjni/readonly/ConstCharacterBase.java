package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.PhysicsSystem;
import ivf.shaded.stephengold.joltjni.Plane;
import ivf.shaded.stephengold.joltjni.RVec3;
import ivf.shaded.stephengold.joltjni.ShapeRefC;
import ivf.shaded.stephengold.joltjni.StateRecorder;
import ivf.shaded.stephengold.joltjni.Vec3;
import ivf.shaded.stephengold.joltjni.enumerate.EGroundState;

public interface ConstCharacterBase extends ConstJoltPhysicsObject {
   float getCosMaxSlopeAngle();

   int getGroundBodyId();

   ConstPhysicsMaterial getGroundMaterial();

   Vec3 getGroundNormal();

   void getGroundNormal(Vec3 var1);

   RVec3 getGroundPosition();

   void getGroundPosition(RVec3 var1);

   EGroundState getGroundState();

   int getGroundSubShapeId();

   long getGroundUserData();

   Vec3 getGroundVelocity();

   void getGroundVelocity(Vec3 var1);

   PhysicsSystem getPhysicsSystem();

   int getRefCount();

   ConstShape getShape();

   void getShape(ShapeRefC var1);

   Plane getSupportingVolume();

   void getSupportingVolume(Plane var1);

   Vec3 getUp();

   void getUp(Vec3 var1);

   boolean isSlopeTooSteep(float var1, float var2, float var3);

   boolean isSlopeTooSteep(Vec3Arg var1);

   boolean isSupported();

   void saveState(StateRecorder var1);
}
