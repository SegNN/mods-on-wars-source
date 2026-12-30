package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Quat;
import ivf.shaded.stephengold.joltjni.Vec3;
import java.nio.FloatBuffer;

public interface QuatArg {
   void copyTo(FloatBuffer var1);

   Quat conjugated();

   float getRotationAngle(Vec3Arg var1);

   float getW();

   float getX();

   float getY();

   float getZ();

   boolean isFinite();

   boolean isNormalized();

   boolean isNormalized(float var1);

   boolean isRotationIdentity();

   boolean isZero();

   float length();

   float lengthSq();

   Quat normalized();

   void put(FloatBuffer var1);

   Vec3 rotateAxisX();

   Vec3 rotateAxisY();

   Vec3 rotateAxisZ();
}
