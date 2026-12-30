package ivf.shaded.stephengold.joltjni.std;

import ivf.shaded.stephengold.joltjni.readonly.ConstJoltPhysicsObject;

public interface RandomNumberEngine extends ConstJoltPhysicsObject {
   long max();

   long min();

   int nextInt();

   long nextUnsigned();

   void seed(int var1);
}
