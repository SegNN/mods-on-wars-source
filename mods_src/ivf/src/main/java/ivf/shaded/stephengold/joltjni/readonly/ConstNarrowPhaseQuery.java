package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.BodyFilter;
import ivf.shaded.stephengold.joltjni.BroadPhaseLayerFilter;
import ivf.shaded.stephengold.joltjni.CastRayCollector;
import ivf.shaded.stephengold.joltjni.CastShapeCollector;
import ivf.shaded.stephengold.joltjni.CollidePointCollector;
import ivf.shaded.stephengold.joltjni.CollideShapeCollector;
import ivf.shaded.stephengold.joltjni.ObjectLayerFilter;
import ivf.shaded.stephengold.joltjni.RRayCast;
import ivf.shaded.stephengold.joltjni.RShapeCast;
import ivf.shaded.stephengold.joltjni.RayCastResult;
import ivf.shaded.stephengold.joltjni.ShapeFilter;
import ivf.shaded.stephengold.joltjni.TransformedShapeCollector;

public interface ConstNarrowPhaseQuery extends ConstJoltPhysicsObject {
   boolean castRay(RRayCast var1, RayCastResult var2);

   boolean castRay(RRayCast var1, RayCastResult var2, BroadPhaseLayerFilter var3);

   boolean castRay(RRayCast var1, RayCastResult var2, BroadPhaseLayerFilter var3, ObjectLayerFilter var4);

   boolean castRay(RRayCast var1, RayCastResult var2, BroadPhaseLayerFilter var3, ObjectLayerFilter var4, BodyFilter var5);

   void castRay(RRayCast var1, ConstRayCastSettings var2, CastRayCollector var3);

   void castRay(RRayCast var1, ConstRayCastSettings var2, CastRayCollector var3, BroadPhaseLayerFilter var4);

   void castRay(RRayCast var1, ConstRayCastSettings var2, CastRayCollector var3, BroadPhaseLayerFilter var4, ObjectLayerFilter var5);

   void castRay(RRayCast var1, ConstRayCastSettings var2, CastRayCollector var3, BroadPhaseLayerFilter var4, ObjectLayerFilter var5, BodyFilter var6);

   void castRay(
      RRayCast var1, ConstRayCastSettings var2, CastRayCollector var3, BroadPhaseLayerFilter var4, ObjectLayerFilter var5, BodyFilter var6, ShapeFilter var7
   );

   void castShape(RShapeCast var1, ConstShapeCastSettings var2, RVec3Arg var3, CastShapeCollector var4);

   void castShape(RShapeCast var1, ConstShapeCastSettings var2, RVec3Arg var3, CastShapeCollector var4, BroadPhaseLayerFilter var5);

   void castShape(RShapeCast var1, ConstShapeCastSettings var2, RVec3Arg var3, CastShapeCollector var4, BroadPhaseLayerFilter var5, ObjectLayerFilter var6);

   void castShape(
      RShapeCast var1, ConstShapeCastSettings var2, RVec3Arg var3, CastShapeCollector var4, BroadPhaseLayerFilter var5, ObjectLayerFilter var6, BodyFilter var7
   );

   void castShape(
      RShapeCast var1,
      ConstShapeCastSettings var2,
      RVec3Arg var3,
      CastShapeCollector var4,
      BroadPhaseLayerFilter var5,
      ObjectLayerFilter var6,
      BodyFilter var7,
      ShapeFilter var8
   );

   void collectTransformedShapes(ConstAaBox var1, TransformedShapeCollector var2);

   void collectTransformedShapes(ConstAaBox var1, TransformedShapeCollector var2, BroadPhaseLayerFilter var3);

   void collectTransformedShapes(ConstAaBox var1, TransformedShapeCollector var2, BroadPhaseLayerFilter var3, ObjectLayerFilter var4);

   void collectTransformedShapes(ConstAaBox var1, TransformedShapeCollector var2, BroadPhaseLayerFilter var3, ObjectLayerFilter var4, BodyFilter var5);

   void collectTransformedShapes(
      ConstAaBox var1, TransformedShapeCollector var2, BroadPhaseLayerFilter var3, ObjectLayerFilter var4, BodyFilter var5, ShapeFilter var6
   );

   void collidePoint(RVec3Arg var1, CollidePointCollector var2);

   void collidePoint(RVec3Arg var1, CollidePointCollector var2, BroadPhaseLayerFilter var3);

   void collidePoint(RVec3Arg var1, CollidePointCollector var2, BroadPhaseLayerFilter var3, ObjectLayerFilter var4);

   void collidePoint(RVec3Arg var1, CollidePointCollector var2, BroadPhaseLayerFilter var3, ObjectLayerFilter var4, BodyFilter var5);

   void collidePoint(RVec3Arg var1, CollidePointCollector var2, BroadPhaseLayerFilter var3, ObjectLayerFilter var4, BodyFilter var5, ShapeFilter var6);

   void collideShape(ConstShape var1, Vec3Arg var2, RMat44Arg var3, ConstCollideShapeSettings var4, RVec3Arg var5, CollideShapeCollector var6);

   void collideShape(
      ConstShape var1, Vec3Arg var2, RMat44Arg var3, ConstCollideShapeSettings var4, RVec3Arg var5, CollideShapeCollector var6, BroadPhaseLayerFilter var7
   );

   void collideShape(
      ConstShape var1,
      Vec3Arg var2,
      RMat44Arg var3,
      ConstCollideShapeSettings var4,
      RVec3Arg var5,
      CollideShapeCollector var6,
      BroadPhaseLayerFilter var7,
      ObjectLayerFilter var8
   );

   void collideShape(
      ConstShape var1,
      Vec3Arg var2,
      RMat44Arg var3,
      ConstCollideShapeSettings var4,
      RVec3Arg var5,
      CollideShapeCollector var6,
      BroadPhaseLayerFilter var7,
      ObjectLayerFilter var8,
      BodyFilter var9
   );

   void collideShape(
      ConstShape var1,
      Vec3Arg var2,
      RMat44Arg var3,
      ConstCollideShapeSettings var4,
      RVec3Arg var5,
      CollideShapeCollector var6,
      BroadPhaseLayerFilter var7,
      ObjectLayerFilter var8,
      BodyFilter var9,
      ShapeFilter var10
   );
}
