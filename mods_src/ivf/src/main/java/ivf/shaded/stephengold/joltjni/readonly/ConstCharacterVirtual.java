package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.CharacterVirtualRefC;
import ivf.shaded.stephengold.joltjni.CharacterVirtualSettings;
import ivf.shaded.stephengold.joltjni.Quat;
import ivf.shaded.stephengold.joltjni.RMat44;
import ivf.shaded.stephengold.joltjni.RVec3;
import ivf.shaded.stephengold.joltjni.TransformedShape;
import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstCharacterVirtual extends ConstCharacterBase {
   Vec3 cancelVelocityTowardsSteepSlopes(Vec3Arg var1);

   boolean canWalkStairs(Vec3Arg var1);

   ConstCharacterContact[] getActiveContacts();

   RVec3 getCenterOfMassPosition();

   RMat44 getCenterOfMassTransform();

   float getCharacterPadding();

   CharacterVirtualSettings getCharacterVirtualSettings();

   boolean getEnhancedInternalEdgeRemoval();

   float getHitReductionCosMaxAngle();

   int getId();

   int getInnerBodyId();

   Vec3 getLinearVelocity();

   void getLinearVelocity(Vec3 var1);

   float getMass();

   boolean getMaxHitsExceeded();

   int getMaxNumHits();

   float getMaxStrength();

   float getPenetrationRecoverySpeed();

   RVec3 getPosition();

   void getPosition(RVec3 var1);

   void getPositionAndRotation(RVec3 var1, Quat var2);

   Quat getRotation();

   Vec3 getShapeOffset();

   TransformedShape getTransformedShape();

   long getUserData();

   RMat44 getWorldTransform();

   boolean hasCollidedWith(int var1);

   boolean hasCollidedWith(ConstCharacterVirtual var1);

   CharacterVirtualRefC toRefC();
}
