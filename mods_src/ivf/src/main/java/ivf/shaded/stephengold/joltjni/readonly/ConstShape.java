package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.AaBox;
import ivf.shaded.stephengold.joltjni.DebugRenderer;
import ivf.shaded.stephengold.joltjni.MassProperties;
import ivf.shaded.stephengold.joltjni.ShapeRefC;
import ivf.shaded.stephengold.joltjni.ShapeResult;
import ivf.shaded.stephengold.joltjni.Stats;
import ivf.shaded.stephengold.joltjni.StreamOut;
import ivf.shaded.stephengold.joltjni.Vec3;
import ivf.shaded.stephengold.joltjni.enumerate.EShapeSubType;
import ivf.shaded.stephengold.joltjni.enumerate.EShapeType;
import java.nio.FloatBuffer;

public interface ConstShape extends ConstJoltPhysicsObject {
   void copyDebugTriangles(FloatBuffer var1);

   int countDebugTriangles();

   void draw(DebugRenderer var1, RMat44Arg var2, Vec3Arg var3, ConstColor var4, boolean var5, boolean var6);

   void drawGetSupportFunction(DebugRenderer var1, RMat44Arg var2, Vec3Arg var3, ConstColor var4, boolean var5);

   Vec3 getCenterOfMass();

   float getInnerRadius();

   ConstShape getLeafShape(int var1, int[] var2);

   AaBox getLocalBounds();

   MassProperties getMassProperties();

   ConstPhysicsMaterial getMaterial(int var1);

   int getRefCount();

   long getRevisionCount();

   Stats getStats();

   int getSubShapeIdBitsRecursive();

   EShapeSubType getSubType();

   EShapeType getType();

   AaBox getWorldSpaceBounds(Mat44Arg var1, Vec3Arg var2);

   AaBox getWorldSpaceBounds(RMat44Arg var1, Vec3Arg var2);

   boolean isValidScale(Vec3Arg var1);

   Vec3 makeScaleValid(Vec3Arg var1);

   boolean mustBeStatic();

   void saveBinaryState(StreamOut var1);

   ShapeResult scaleShape(Vec3Arg var1);

   ShapeRefC toRefC();
}
