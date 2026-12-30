package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.StreamOut;
import ivf.shaded.stephengold.joltjni.streamutils.MaterialToIdMap;
import ivf.shaded.stephengold.joltjni.streamutils.SharedSettingsToIdMap;
import java.nio.IntBuffer;

public interface ConstSoftBodySharedSettings extends ConstJoltPhysicsObject {
   int countEdgeConstraints();

   int countFaces();

   int countPinnedVertices();

   int countRodBendTwistConstraints();

   int countRodStretchShearConstraints();

   int countVertices();

   int countVolumeConstraints();

   ConstEdge[] getEdgeConstraints();

   ConstRodBendTwist[] getRodBendTwistConstraints();

   ConstRodStretchShear[] getRodStretchShearConstraints();

   ConstVertex getVertex(int var1);

   ConstVertex[] getVertices();

   void putEdgeIndices(IntBuffer var1);

   void putFaceIndices(IntBuffer var1);

   void putRodIndices(IntBuffer var1);

   void saveBinaryState(StreamOut var1);

   void saveWithMaterials(StreamOut var1, SharedSettingsToIdMap var2, MaterialToIdMap var3);
}
