package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.AaBoxCast;
import ivf.shaded.stephengold.joltjni.BroadPhaseLayerFilter;
import ivf.shaded.stephengold.joltjni.CastShapeBodyCollector;
import ivf.shaded.stephengold.joltjni.CollideShapeBodyCollector;
import ivf.shaded.stephengold.joltjni.ObjectLayerFilter;
import ivf.shaded.stephengold.joltjni.RayCast;
import ivf.shaded.stephengold.joltjni.RayCastBodyCollector;

public interface ConstBroadPhaseQuery extends ConstJoltPhysicsObject {
   void castAaBox(AaBoxCast var1, CastShapeBodyCollector var2);

   void castAaBox(AaBoxCast var1, CastShapeBodyCollector var2, BroadPhaseLayerFilter var3);

   void castAaBox(AaBoxCast var1, CastShapeBodyCollector var2, BroadPhaseLayerFilter var3, ObjectLayerFilter var4);

   void castRay(RayCast var1, RayCastBodyCollector var2);

   void castRay(RayCast var1, RayCastBodyCollector var2, BroadPhaseLayerFilter var3);

   void castRay(RayCast var1, RayCastBodyCollector var2, BroadPhaseLayerFilter var3, ObjectLayerFilter var4);

   void collideAaBox(ConstAaBox var1, CollideShapeBodyCollector var2);

   void collideAaBox(ConstAaBox var1, CollideShapeBodyCollector var2, BroadPhaseLayerFilter var3);

   void collideAaBox(ConstAaBox var1, CollideShapeBodyCollector var2, BroadPhaseLayerFilter var3, ObjectLayerFilter var4);

   void collideOrientedBox(ConstOrientedBox var1, CollideShapeBodyCollector var2);

   void collideOrientedBox(ConstOrientedBox var1, CollideShapeBodyCollector var2, BroadPhaseLayerFilter var3);

   void collideOrientedBox(ConstOrientedBox var1, CollideShapeBodyCollector var2, BroadPhaseLayerFilter var3, ObjectLayerFilter var4);

   void collidePoint(float var1, float var2, float var3, CollideShapeBodyCollector var4, BroadPhaseLayerFilter var5);

   void collidePoint(float var1, float var2, float var3, CollideShapeBodyCollector var4, BroadPhaseLayerFilter var5, ObjectLayerFilter var6);

   void collidePoint(Vec3Arg var1, CollideShapeBodyCollector var2);

   void collidePoint(Vec3Arg var1, CollideShapeBodyCollector var2, BroadPhaseLayerFilter var3);

   void collidePoint(Vec3Arg var1, CollideShapeBodyCollector var2, BroadPhaseLayerFilter var3, ObjectLayerFilter var4);

   void collideSphere(float var1, float var2, float var3, float var4, CollideShapeBodyCollector var5);

   void collideSphere(float var1, float var2, float var3, float var4, CollideShapeBodyCollector var5, BroadPhaseLayerFilter var6);

   void collideSphere(float var1, float var2, float var3, float var4, CollideShapeBodyCollector var5, BroadPhaseLayerFilter var6, ObjectLayerFilter var7);

   void collideSphere(Vec3Arg var1, float var2, CollideShapeBodyCollector var3);

   void collideSphere(Vec3Arg var1, float var2, CollideShapeBodyCollector var3, BroadPhaseLayerFilter var4);

   void collideSphere(Vec3Arg var1, float var2, CollideShapeBodyCollector var3, BroadPhaseLayerFilter var4, ObjectLayerFilter var5);
}
