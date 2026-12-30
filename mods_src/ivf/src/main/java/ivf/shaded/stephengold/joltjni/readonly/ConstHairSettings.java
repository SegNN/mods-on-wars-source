package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Float3;
import ivf.shaded.stephengold.joltjni.StreamOut;
import ivf.shaded.stephengold.joltjni.Vec3;
import java.nio.IntBuffer;

public interface ConstHairSettings extends ConstJoltPhysicsObject {
   int countMaterials();

   int countRenderStrands();

   int countRenderVertices();

   int countScalpTriangles();

   int countScalpVertices();

   int countSimStrands();

   Vec3 getInitialGravity();

   ConstHairMaterial getMaterial(int var1);

   int getNumIterationsPerSecond();

   ConstRStrand getRenderStrand(int var1);

   int getScalpNumSkinWeightsPerVertex();

   ConstIndexedTriangleNoMaterial getScalpTriangle(int var1);

   Float3 getScalpVertex(int var1);

   ConstSStrand getSimStrand(int var1);

   ConstAaBox getSimulationBounds();

   void putEdgeIndices(IntBuffer var1);

   void saveBinaryState(StreamOut var1);
}
