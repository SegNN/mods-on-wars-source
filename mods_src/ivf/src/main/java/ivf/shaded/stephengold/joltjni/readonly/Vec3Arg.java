package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Float3;
import ivf.shaded.stephengold.joltjni.RVec3;
import ivf.shaded.stephengold.joltjni.Vec3;
import java.nio.FloatBuffer;

public interface Vec3Arg {
   Vec3 abs();

   void copyTo(float[] var1);

   void copyTo(float[] var1, int var2);

   void copyTo(FloatBuffer var1);

   void copyTo(FloatBuffer var1, int var2);

   Vec3 cross(Vec3Arg var1);

   float dot(Vec3Arg var1);

   float get(int var1);

   Vec3 getNormalizedPerpendicular();

   Vec3 getSign();

   float getX();

   float getY();

   float getZ();

   boolean isFinite();

   boolean isNan();

   boolean isNearZero();

   boolean isNearZero(float var1);

   boolean isNormalized();

   boolean isNormalized(float var1);

   boolean isClose(Vec3Arg var1, float var2);

   float length();

   float lengthSq();

   Vec3 normalized();

   Vec3 normalizedOr(Vec3Arg var1);

   void put(FloatBuffer var1);

   Vec3 reciprocal();

   float reduceMax();

   float reduceMin();

   void storeFloat3(Float3 var1);

   Vec3 swizzle(int var1, int var2, int var3);

   float[] toArray();

   FloatBuffer toBuffer();

   RVec3 toRVec3();
}
