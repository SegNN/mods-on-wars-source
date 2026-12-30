package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Mat44;
import ivf.shaded.stephengold.joltjni.Quat;
import ivf.shaded.stephengold.joltjni.RMat44;
import ivf.shaded.stephengold.joltjni.RVec3;
import ivf.shaded.stephengold.joltjni.Vec3;
import java.nio.FloatBuffer;

public interface RMat44Arg extends ConstJoltPhysicsObject {
   Vec3 getAxisX();

   Vec3 getAxisY();

   Vec3 getAxisZ();

   Vec3 getDiagonal3();

   double getElement(int var1, int var2);

   Quat getQuaternion();

   RVec3 getTranslation();

   RMat44 inversed();

   RMat44 inversedRotationTranslation();

   boolean isEqual(RMat44Arg var1);

   boolean isIdentity();

   RMat44 multiply(Mat44Arg var1);

   RMat44 multiply(RMat44Arg var1);

   Vec3 multiply3x3(Vec3Arg var1);

   Vec3 multiply3x3Transposed(Vec3Arg var1);

   RVec3 multiply3x4(RVec3Arg var1);

   RVec3 multiply3x4(Vec3Arg var1);

   void multiply3x4InPlace(RVec3 var1);

   RMat44 postTranslated(RVec3Arg var1);

   RMat44 postTranslated(Vec3Arg var1);

   void put3x3ColumnMajor(FloatBuffer var1);

   void putColumnMajor(FloatBuffer var1);

   Mat44 toMat44();
}
