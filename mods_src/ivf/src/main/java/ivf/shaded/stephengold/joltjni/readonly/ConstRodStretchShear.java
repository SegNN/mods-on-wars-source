package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Quat;

public interface ConstRodStretchShear extends ConstJoltPhysicsObject {
   Quat getBishop();

   float getCompliance();

   float getInvMass();

   float getLength();

   int getVertex(int var1);
}
