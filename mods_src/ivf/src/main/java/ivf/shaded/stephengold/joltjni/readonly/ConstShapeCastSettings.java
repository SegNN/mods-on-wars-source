package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.enumerate.EBackFaceMode;

public interface ConstShapeCastSettings extends ConstCollideSettingsBase {
   EBackFaceMode getBackFaceModeConvex();

   EBackFaceMode getBackFaceModeTriangles();

   float getExtraConvexRadius();

   boolean getReturnDeepestPoint();

   boolean getUseShrunkenShapeAndConvexRadius();
}
