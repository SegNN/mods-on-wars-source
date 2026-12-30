package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Mat44;
import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstTransformedConvexObject extends ConstJoltPhysicsObject {
   Vec3 getSupport(Vec3Arg var1);

   Mat44 getTransform();
}
