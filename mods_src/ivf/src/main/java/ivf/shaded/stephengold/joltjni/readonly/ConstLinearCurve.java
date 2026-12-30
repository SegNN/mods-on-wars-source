package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.StreamOut;

public interface ConstLinearCurve extends ConstJoltPhysicsObject {
   int countPoints();

   float getMaxX();

   float getMinX();

   float getPointX(int var1);

   float getPointY(int var1);

   float getValue(float var1);

   void saveBinaryState(StreamOut var1);
}
