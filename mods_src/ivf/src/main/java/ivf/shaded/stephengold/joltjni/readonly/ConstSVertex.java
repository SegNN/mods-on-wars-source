package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Float3;
import ivf.shaded.stephengold.joltjni.Float4;

public interface ConstSVertex extends ConstJoltPhysicsObject {
   Float4 getBishop();

   float getInvMass();

   float getLength();

   Float4 getOmega0();

   Float3 getPosition();

   float getStrandFraction();
}
