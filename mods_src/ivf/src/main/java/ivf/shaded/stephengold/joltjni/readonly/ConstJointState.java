package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Quat;
import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstJointState extends ConstJoltPhysicsObject {
   Quat getRotation();

   void getRotation(Quat var1);

   Vec3 getTranslation();

   void getTranslation(Vec3 var1);
}
