package ivf.shaded.stephengold.joltjni.readonly;

import java.nio.FloatBuffer;

public interface ConstTriangle extends ConstJoltPhysicsObject {
   int getMaterialIndex();

   int getUserData();

   void putVertices(FloatBuffer var1);
}
