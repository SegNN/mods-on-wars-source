package ivf.shaded.stephengold.joltjni.readonly;

import java.nio.FloatBuffer;

public interface ConstSoftBodyMotionProperties extends ConstMotionProperties {
   boolean getEnableSkinConstraints();

   ConstFace getFace(int var1);

   ConstFace[] getFaces();

   int getNumIterations();

   ConstSoftBodySharedSettings getSettings();

   float getSkinnedMaxDistanceMultiplier();

   ConstSoftBodyVertex getVertex(int var1);

   ConstSoftBodyVertex[] getVertices();

   void putPinLocations(RVec3Arg var1, FloatBuffer var2);

   void putVertexLocations(RVec3Arg var1, FloatBuffer var2);
}
