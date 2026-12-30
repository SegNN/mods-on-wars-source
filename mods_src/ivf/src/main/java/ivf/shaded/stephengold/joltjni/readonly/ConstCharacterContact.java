package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.RVec3;
import ivf.shaded.stephengold.joltjni.Vec3;
import ivf.shaded.stephengold.joltjni.enumerate.EMotionType;

public interface ConstCharacterContact extends ConstCharacterContactKey {
   boolean getCanPushCharacter();

   ConstCharacterVirtual getCharacterB();

   Vec3 getContactNormal();

   void getContactNormal(Vec3 var1);

   float getDistance();

   float getFraction();

   boolean getHadCollision();

   boolean getIsBackFacingContact();

   boolean getIsSensorB();

   Vec3 getLinearVelocity();

   void getLinearVelocity(Vec3 var1);

   EMotionType getMotionTypeB();

   RVec3 getPosition();

   void getPosition(RVec3 var1);

   Vec3 getSurfaceNormal();

   void getSurfaceNormal(Vec3 var1);

   long getUserData();

   boolean getWasDiscarded();
}
