package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Float3;

public interface ConstVertex extends ConstJoltPhysicsObject {
   float getInvMass();

   Float3 getPosition();

   Float3 getVelocity();
}
