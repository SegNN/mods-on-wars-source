package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.enumerate.ERenderStrandColor;

public interface ConstDrawSettings extends ConstJoltPhysicsObject {
   boolean getDrawAngularVelocity();

   boolean getDrawGridDensity();

   boolean getDrawGridVelocity();

   boolean getDrawInitialGravity();

   boolean getDrawNeutralDensity();

   boolean getDrawOrientations();

   boolean getDrawRenderStrands();

   boolean getDrawRods();

   boolean getDrawSkinPoints();

   boolean getDrawUnloadedRods();

   boolean getDrawVertexVelocity();

   ERenderStrandColor getRenderStrandColor();

   int getSimulationStrandBegin();

   int getSimulationStrandEnd();
}
