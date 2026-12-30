package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.StreamOut;
import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstPathConstraintPath extends ConstSerializableObject {
   float getClosestPoint(Vec3Arg var1, float var2);

   float getPathMaxFraction();

   void getPointOnPath(float var1, Vec3 var2, Vec3 var3, Vec3 var4, Vec3 var5);

   boolean isLooping();

   void saveBinaryState(StreamOut var1);
}
