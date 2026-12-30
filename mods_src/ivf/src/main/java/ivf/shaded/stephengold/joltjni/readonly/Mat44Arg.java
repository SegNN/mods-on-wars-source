package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Mat44;
import ivf.shaded.stephengold.joltjni.Quat;
import ivf.shaded.stephengold.joltjni.Vec3;
import java.nio.FloatBuffer;

public interface Mat44Arg extends ConstJoltPhysicsObject {
   Vec3 getAxisX();

   Vec3 getAxisY();

   Vec3 getAxisZ();

   Vec3 getDiagonal3();

   float getElement(int var1, int var2);

   Quat getQuaternion();

   Vec3 getTranslation();

   Mat44 inversed();

   Mat44 inversed3x3();

   Mat44 inversedRotationTranslation();

   boolean isEqual(Mat44Arg var1);

   boolean isIdentity();

   Mat44 multiply(Mat44Arg var1);

   Mat44 multiply3x3(Mat44Arg var1);

   Vec3 multiply3x3(Vec3Arg var1);

   Vec3 multiply3x3Transposed(Vec3Arg var1);

   Vec3 multiply3x4(ConstFloat3 var1);

   Vec3 multiply3x4(Vec3Arg var1);

   void multiply3x4InPlace(Vec3 var1);

   Mat44 postTranslated(Vec3Arg var1);

   void putColumnMajor(FloatBuffer var1);
}
