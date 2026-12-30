package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstBoxShapeSettings extends ConstConvexShapeSettings {
   float getConvexRadius();

   Vec3 getHalfExtent();

   void getHalfExtent(Vec3 var1);
}
