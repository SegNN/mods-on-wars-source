package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Quat;

public interface ConstRodBendTwist extends ConstJoltPhysicsObject {
   float getCompliance();

   Quat getOmega0();

   int getRod(int var1);
}
