package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.AaBox;
import ivf.shaded.stephengold.joltjni.CastRayCollector;
import ivf.shaded.stephengold.joltjni.CastShapeCollector;
import ivf.shaded.stephengold.joltjni.CollidePointCollector;
import ivf.shaded.stephengold.joltjni.CollideShapeCollector;
import ivf.shaded.stephengold.joltjni.Float3;
import ivf.shaded.stephengold.joltjni.GetTrianglesContext;
import ivf.shaded.stephengold.joltjni.Quat;
import ivf.shaded.stephengold.joltjni.RRayCast;
import ivf.shaded.stephengold.joltjni.RShapeCast;
import ivf.shaded.stephengold.joltjni.RVec3;
import ivf.shaded.stephengold.joltjni.RayCastResult;
import ivf.shaded.stephengold.joltjni.ShapeFilter;
import ivf.shaded.stephengold.joltjni.SupportingFace;
import ivf.shaded.stephengold.joltjni.TransformedShapeCollector;
import java.nio.FloatBuffer;

public interface ConstTransformedShape extends ConstJoltPhysicsObject {
   boolean castRay(RRayCast var1, RayCastResult var2);

   void castRay(RRayCast var1, ConstRayCastSettings var2, CastRayCollector var3, ShapeFilter var4);

   void castShape(RShapeCast var1, ConstShapeCastSettings var2, RVec3Arg var3, CastShapeCollector var4, ShapeFilter var5);

   void collectTransformedShapes(ConstAaBox var1, TransformedShapeCollector var2, ShapeFilter var3);

   void collidePoint(RVec3Arg var1, CollidePointCollector var2, ShapeFilter var3);

   void collideShape(ConstShape var1, Vec3Arg var2, RMat44Arg var3, ConstCollideShapeSettings var4, RVec3Arg var5, CollideShapeCollector var6);

   void collideShape(ConstShape var1, Vec3Arg var2, RMat44Arg var3, ConstCollideShapeSettings var4, RVec3Arg var5, CollideShapeCollector var6, ShapeFilter var7);

   void copyDebugTriangles(FloatBuffer var1);

   int countDebugTriangles();

   RMat44Arg getCenterOfMassTransform();

   ConstShape getShape();

   RVec3 getShapePositionCom();

   Quat getShapeRotation();

   Float3 getShapeScale();

   void getSupportingFace(int var1, Vec3Arg var2, RVec3Arg var3, SupportingFace var4);

   int getTrianglesNext(GetTrianglesContext var1, int var2, FloatBuffer var3);

   void getTrianglesStart(GetTrianglesContext var1, ConstAaBox var2, RVec3Arg var3);

   AaBox getWorldSpaceBounds();
}
