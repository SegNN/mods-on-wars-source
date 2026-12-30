package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Float3;
import java.nio.FloatBuffer;

public interface ConstVertexList {
   int capacity();

   boolean empty();

   Float3 get(int var1);

   int size();

   FloatBuffer toDirectBuffer();
}
