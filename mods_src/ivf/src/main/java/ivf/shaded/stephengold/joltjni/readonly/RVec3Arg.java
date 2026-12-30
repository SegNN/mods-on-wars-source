package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.RVec3;
import ivf.shaded.stephengold.joltjni.Vec3;
import java.nio.DoubleBuffer;

public interface RVec3Arg {
   void copyTo(DoubleBuffer var1);

   RVec3 cross(RVec3Arg var1);

   double dot(RVec3Arg var1);

   double get(int var1);

   Object getX();

   Object getY();

   Object getZ();

   boolean isFinite();

   boolean isNan();

   boolean isNearZero();

   boolean isNearZero(double var1);

   boolean isNormalized();

   boolean isNormalized(double var1);

   double length();

   double lengthSq();

   RVec3 normalized();

   RVec3 reciprocal();

   double[] toArray();

   Vec3 toVec3();

   float x();

   double xx();

   float y();

   double yy();

   float z();

   double zz();
}
