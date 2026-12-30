package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Support;
import ivf.shaded.stephengold.joltjni.SupportBuffer;
import ivf.shaded.stephengold.joltjni.Vec3;
import ivf.shaded.stephengold.joltjni.enumerate.ESupportMode;

public interface ConstConvexShape extends ConstShape {
   float getDensity();

   void getSubmergedVolume(Mat44Arg var1, Vec3Arg var2, ConstPlane var3, float[] var4, float[] var5, Vec3 var6, RVec3Arg var7);

   Support getSupportFunction(ESupportMode var1, SupportBuffer var2, Vec3Arg var3);
}
