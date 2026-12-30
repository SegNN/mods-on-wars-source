package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.BodyCreationSettings;
import ivf.shaded.stephengold.joltjni.Quat;
import ivf.shaded.stephengold.joltjni.RMat44;
import ivf.shaded.stephengold.joltjni.RVec3;
import ivf.shaded.stephengold.joltjni.ShapeRefC;
import ivf.shaded.stephengold.joltjni.SoftBodyCreationSettings;
import ivf.shaded.stephengold.joltjni.TransformedShape;
import ivf.shaded.stephengold.joltjni.Vec3;
import ivf.shaded.stephengold.joltjni.enumerate.EBodyType;
import ivf.shaded.stephengold.joltjni.enumerate.EMotionType;
import java.nio.DoubleBuffer;

public interface ConstBody extends ConstJoltPhysicsObject {
   boolean canBeKinematicOrDynamic();

   Vec3 getAccumulatedForce();

   void getAccumulatedForce(Vec3 var1);

   Vec3 getAccumulatedTorque();

   void getAccumulatedTorque(Vec3 var1);

   boolean getAllowSleeping();

   Vec3 getAngularVelocity();

   void getAngularVelocity(Vec3 var1);

   BodyCreationSettings getBodyCreationSettings();

   EBodyType getBodyType();

   int getBroadPhaseLayer();

   RVec3 getCenterOfMassPosition();

   void getCenterOfMassPosition(DoubleBuffer var1);

   void getCenterOfMassPosition(RVec3 var1);

   RMat44 getCenterOfMassTransform();

   ConstCollisionGroup getCollisionGroup();

   boolean getEnhancedInternalEdgeRemoval();

   float getFriction();

   int getId();

   RMat44 getInverseCenterOfMassTransform();

   Vec3 getLinearVelocity();

   void getLinearVelocity(Vec3 var1);

   ConstMotionProperties getMotionProperties();

   ConstMotionProperties getMotionPropertiesUnchecked();

   EMotionType getMotionType();

   int getObjectLayer();

   RVec3 getPosition();

   void getPosition(RVec3 var1);

   void getPositionAndRotation(RVec3 var1, Quat var2);

   float getRestitution();

   Quat getRotation();

   void getRotation(Quat var1);

   ConstShape getShape();

   void getShape(ShapeRefC var1);

   SoftBodyCreationSettings getSoftBodyCreationSettings();

   TransformedShape getTransformedShape();

   long getUserData();

   ConstAaBox getWorldSpaceBounds();

   Vec3 getWorldSpaceSurfaceNormal(int var1, double var2, double var4, double var6);

   void getWorldSpaceSurfaceNormal(int var1, double var2, double var4, double var6, Vec3 var8);

   Vec3 getWorldSpaceSurfaceNormal(int var1, RVec3Arg var2);

   void getWorldSpaceSurfaceNormal(int var1, RVec3Arg var2, Vec3 var3);

   RMat44 getWorldTransform();

   boolean isActive();

   boolean isDynamic();

   boolean isInBroadPhase();

   boolean isKinematic();

   boolean isRigidBody();

   boolean isSensor();

   boolean isSoftBody();

   boolean isStatic();
}
