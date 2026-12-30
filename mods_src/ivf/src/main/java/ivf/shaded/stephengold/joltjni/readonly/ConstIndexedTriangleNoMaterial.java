package ivf.shaded.stephengold.joltjni.readonly;

import java.nio.IntBuffer;

public interface ConstIndexedTriangleNoMaterial extends ConstJoltPhysicsObject {
   int getIdx(int var1);

   boolean isEqual(ConstIndexedTriangleNoMaterial var1);

   void put(IntBuffer var1);
}
