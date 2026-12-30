package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.enumerate.ELraType;

public interface ConstVertexAttributes extends ConstJoltPhysicsObject {
   float getBendCompliance();

   float getCompliance();

   float getLraMaxDistanceMultiplier();

   ELraType getLraType();

   float getShearCompliance();
}
