package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.enumerate.EBackFaceMode;

public interface ConstCollideShapeSettings extends ConstCollideSettingsBase {
   EBackFaceMode getBackFaceMode();

   float getInternalEdgeRemovalVertexToleranceSq();

   float getMaxSeparationDistance();
}
