package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.CharacterRefC;
import ivf.shaded.stephengold.joltjni.CharacterSettings;
import ivf.shaded.stephengold.joltjni.Quat;
import ivf.shaded.stephengold.joltjni.RMat44;
import ivf.shaded.stephengold.joltjni.RVec3;
import ivf.shaded.stephengold.joltjni.TransformedShape;
import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstCharacter extends ConstCharacterBase {
   int getBodyId();

   RVec3 getCenterOfMassPosition();

   RVec3 getCenterOfMassPosition(boolean var1);

   void getCenterOfMassPosition(boolean var1, RVec3 var2);

   void getCenterOfMassPosition(RVec3 var1);

   CharacterSettings getCharacterSettings();

   CharacterSettings getCharacterSettings(boolean var1);

   int getLayer();

   int getLayer(boolean var1);

   Vec3 getLinearVelocity();

   Vec3 getLinearVelocity(boolean var1);

   void getLinearVelocity(boolean var1, Vec3 var2);

   void getLinearVelocity(Vec3 var1);

   RVec3 getPosition();

   RVec3 getPosition(boolean var1);

   void getPosition(boolean var1, RVec3 var2);

   void getPosition(RVec3 var1);

   void getPositionAndRotation(RVec3 var1, Quat var2);

   void getPositionAndRotation(RVec3 var1, Quat var2, boolean var3);

   Quat getRotation();

   Quat getRotation(boolean var1);

   void getRotation(boolean var1, Quat var2);

   void getRotation(Quat var1);

   TransformedShape getTransformedShape();

   TransformedShape getTransformedShape(boolean var1);

   RMat44 getWorldTransform();

   RMat44 getWorldTransform(boolean var1);

   CharacterRefC toRefC();
}
