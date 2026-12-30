package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstSphere extends ConstJoltPhysicsObject {
   Vec3 getCenter();

   float getRadius();

   Vec3 getSupport(Vec3Arg var1);
}
