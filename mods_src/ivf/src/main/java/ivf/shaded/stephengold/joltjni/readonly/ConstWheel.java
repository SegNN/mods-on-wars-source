package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.RVec3;
import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstWheel extends ConstJoltPhysicsObject {
   float getAngularVelocity();

   int getContactBodyId();

   Vec3 getContactLateral();

   void getContactLateral(Vec3 var1);

   Vec3 getContactLongitudinal();

   void getContactLongitudinal(Vec3 var1);

   Vec3 getContactNormal();

   void getContactNormal(Vec3 var1);

   Vec3 getContactPointVelocity();

   void getContactPointVelocity(Vec3 var1);

   RVec3 getContactPosition();

   void getContactPosition(RVec3 var1);

   int getContactSubShapeId();

   float getLateralLambda();

   float getLongitudinalLambda();

   float getRotationAngle();

   ConstWheelSettings getSettings();

   float getSteerAngle();

   float getSuspensionLambda();

   float getSuspensionLength();

   boolean hasContact();

   boolean hasHitHardPoint();
}
