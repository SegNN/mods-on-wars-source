package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.enumerate.EBackFaceMode;

public interface ConstRayCastSettings extends ConstJoltPhysicsObject {
   EBackFaceMode getBackFaceModeConvex();

   EBackFaceMode getBackFaceModeTriangles();

   boolean getTreatConvexAsSolid();
}
