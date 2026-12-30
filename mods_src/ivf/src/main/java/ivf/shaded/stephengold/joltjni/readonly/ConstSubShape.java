package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Mat44;
import ivf.shaded.stephengold.joltjni.Quat;
import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstSubShape extends ConstJoltPhysicsObject {
   Mat44 getLocalTransformNoScale(Vec3Arg var1);

   Vec3 getPositionCom();

   void getPositionCom(Vec3 var1);

   Quat getRotation();

   void getRotation(Quat var1);

   ConstShape getShape();

   boolean isValidScale(Vec3Arg var1);

   Vec3 transformScale(Vec3Arg var1);
}
