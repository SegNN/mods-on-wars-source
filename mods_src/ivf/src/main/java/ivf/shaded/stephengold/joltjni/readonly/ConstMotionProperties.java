package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Mat44;
import ivf.shaded.stephengold.joltjni.Quat;
import ivf.shaded.stephengold.joltjni.UVec4;
import ivf.shaded.stephengold.joltjni.Vec3;
import ivf.shaded.stephengold.joltjni.enumerate.EMotionQuality;

public interface ConstMotionProperties extends ConstJoltPhysicsObject {
   Vec3 getAccumulatedForce();

   void getAccumulatedForce(Vec3 var1);

   Vec3 getAccumulatedTorque();

   void getAccumulatedTorque(Vec3 var1);

   int getAllowedDofs();

   boolean getAllowSleeping();

   float getAngularDamping();

   UVec4 getAngularDofsMask();

   Vec3 getAngularVelocity();

   void getAngularVelocity(Vec3 var1);

   float getGravityFactor();

   Quat getInertiaRotation();

   void getInertiaRotation(Quat var1);

   Vec3 getInverseInertiaDiagonal();

   void getInverseInertiaDiagonal(Vec3 var1);

   float getInverseMass();

   float getInverseMassUnchecked();

   float getLinearDamping();

   Vec3 getLinearVelocity();

   void getLinearVelocity(Vec3 var1);

   Mat44 getLocalSpaceInverseInertia();

   float getMaxAngularVelocity();

   float getMaxLinearVelocity();

   EMotionQuality getMotionQuality();

   int getNumPositionStepsOverride();

   int getNumVelocityStepsOverride();
}
