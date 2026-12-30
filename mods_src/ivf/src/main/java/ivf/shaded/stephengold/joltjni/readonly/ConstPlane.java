package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Vec3;
import java.nio.FloatBuffer;

public interface ConstPlane {
   void copyTo(FloatBuffer var1);

   float getConstant();

   Vec3 getNormal();

   float getNormalX();

   float getNormalY();

   float getNormalZ();

   void put(FloatBuffer var1);

   float signedDistance(Vec3Arg var1);
}
