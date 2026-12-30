package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Mat44;
import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstOrientedBox extends ConstJoltPhysicsObject {
   Vec3 getHalfExtents();

   Mat44 getOrientation();
}
