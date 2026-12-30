package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.StreamOut;

public interface ConstGradient extends ConstJoltPhysicsObject {
   float getMax();

   float getMaxFraction();

   float getMin();

   float getMinFraction();

   void saveBinaryState(StreamOut var1);
}
