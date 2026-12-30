package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Mat44;
import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstMassProperties extends ConstJoltPhysicsObject {
   boolean decomposePrincipalMomentsOfInertia(Mat44 var1, Vec3 var2);

   Mat44 getInertia();

   float getMass();

   boolean isEqual(ConstMassProperties var1);
}
