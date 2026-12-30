package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.ChbEdge;
import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstChbFace extends ConstJoltPhysicsObject {
   Vec3 getCentroid();

   ChbEdge getFirstEdge();

   Vec3 getNormal();

   boolean isFacing(Vec3Arg var1);
}
