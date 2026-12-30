package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.MassProperties;
import ivf.shaded.stephengold.joltjni.Quat;
import ivf.shaded.stephengold.joltjni.RVec3;
import ivf.shaded.stephengold.joltjni.StreamOut;
import ivf.shaded.stephengold.joltjni.Vec3;
import ivf.shaded.stephengold.joltjni.enumerate.EMotionQuality;
import ivf.shaded.stephengold.joltjni.enumerate.EMotionType;
import ivf.shaded.stephengold.joltjni.enumerate.EOverrideMassProperties;
import ivf.shaded.stephengold.joltjni.streamutils.GroupFilterToIdMap;
import ivf.shaded.stephengold.joltjni.streamutils.MaterialToIdMap;
import ivf.shaded.stephengold.joltjni.streamutils.ShapeToIdMap;

public interface ConstBodyCreationSettings extends ConstJoltPhysicsObject {
   boolean getAllowDynamicOrKinematic();

   int getAllowedDofs();

   boolean getAllowSleeping();

   float getAngularDamping();

   Vec3 getAngularVelocity();

   void getAngularVelocity(Vec3 var1);

   boolean getApplyGyroscopicForce();

   boolean getCollideKinematicVsNonDynamic();

   ConstCollisionGroup getCollisionGroup();

   boolean getEnhancedInternalEdgeRemoval();

   float getFriction();

   float getGravityFactor();

   float getInertiaMultiplier();

   boolean getIsSensor();

   float getLinearDamping();

   Vec3 getLinearVelocity();

   void getLinearVelocity(Vec3 var1);

   MassProperties getMassProperties();

   ConstMassProperties getMassPropertiesOverride();

   float getMaxAngularVelocity();

   float getMaxLinearVelocity();

   EMotionQuality getMotionQuality();

   EMotionType getMotionType();

   int getNumPositionStepsOverride();

   int getNumVelocityStepsOverride();

   int getObjectLayer();

   EOverrideMassProperties getOverrideMassProperties();

   RVec3 getPosition();

   void getPosition(RVec3 var1);

   float getRestitution();

   Quat getRotation();

   void getRotation(Quat var1);

   ConstShape getShape();

   ConstShapeSettings getShapeSettings();

   boolean getUseManifoldReduction();

   long getUserData();

   boolean hasMassProperties();

   boolean isEqual(ConstBodyCreationSettings var1);

   void saveBinaryState(StreamOut var1);

   void saveWithChildren(StreamOut var1, ShapeToIdMap var2, MaterialToIdMap var3, GroupFilterToIdMap var4);
}
