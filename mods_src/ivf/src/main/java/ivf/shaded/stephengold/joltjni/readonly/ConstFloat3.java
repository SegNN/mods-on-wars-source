package ivf.shaded.stephengold.joltjni.readonly;

import java.nio.FloatBuffer;

public interface ConstFloat3 {
   void copyTo(FloatBuffer var1);

   float get(int var1);

   void put(FloatBuffer var1);

   float x();

   float y();

   float z();
}
