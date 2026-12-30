package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Quat;
import ivf.shaded.stephengold.joltjni.RVec3;
import ivf.shaded.stephengold.joltjni.StreamOut;
import ivf.shaded.stephengold.joltjni.streamutils.GroupFilterToIdMap;
import ivf.shaded.stephengold.joltjni.streamutils.MaterialToIdMap;
import ivf.shaded.stephengold.joltjni.streamutils.SharedSettingsToIdMap;

public interface ConstSoftBodyCreationSettings extends ConstJoltPhysicsObject {
   boolean getAllowSleeping();

   ConstCollisionGroup getCollisionGroup();

   boolean getFacesDoubleSided();

   float getFriction();

   float getGravityFactor();

   float getLinearDamping();

   boolean getMakeRotationIdentity();

   float getMaxLinearVelocity();

   int getNumIterations();

   int getObjectLayer();

   RVec3 getPosition();

   float getPressure();

   float getRestitution();

   Quat getRotation();

   ConstSoftBodySharedSettings getSettings();

   boolean getUpdatePosition();

   long getUserData();

   float getVertexRadius();

   void saveBinaryState(StreamOut var1);

   void saveWithChildren(StreamOut var1, SharedSettingsToIdMap var2, MaterialToIdMap var3, GroupFilterToIdMap var4);
}
