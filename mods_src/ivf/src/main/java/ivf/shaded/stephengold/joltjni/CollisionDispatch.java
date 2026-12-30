package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstCollideShapeSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.Mat44Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;

public final class CollisionDispatch {
   private CollisionDispatch() {
   }

   public static void sCollideShapeVsShape(
      ConstShape shape1,
      ConstShape shape2,
      Vec3Arg scale1,
      Vec3Arg scale2,
      Mat44Arg comTransform1,
      Mat44Arg comTransform2,
      SubShapeIdCreator creator1,
      SubShapeIdCreator creator2,
      ConstCollideShapeSettings collideShapeSettings,
      CollideShapeCollector collector
   ) {
      sCollideShapeVsShape(shape1, shape2, scale1, scale2, comTransform1, comTransform2, creator1, creator2, collideShapeSettings, collector, new ShapeFilter());
   }

   public static void sCollideShapeVsShape(
      ConstShape shape1,
      ConstShape shape2,
      Vec3Arg scale1,
      Vec3Arg scale2,
      Mat44Arg comTransform1,
      Mat44Arg comTransform2,
      SubShapeIdCreator creator1,
      SubShapeIdCreator creator2,
      ConstCollideShapeSettings collideShapeSettings,
      CollideShapeCollector collector,
      ShapeFilter filter
   ) {
      long shape1Va = shape1.targetVa();
      long shape2Va = shape2.targetVa();
      float s1x = scale1.getX();
      float s1y = scale1.getY();
      float s1z = scale1.getZ();
      float s2x = scale2.getX();
      float s2y = scale2.getY();
      float s2z = scale2.getZ();
      long comTransform1Va = comTransform1.targetVa();
      long comTransform2Va = comTransform2.targetVa();
      long creator1Va = creator1.targetVa();
      long creator2Va = creator2.targetVa();
      long settingsVa = collideShapeSettings.targetVa();
      long collectorVa = collector.targetVa();
      long filterVa = filter.targetVa();
      sCollideShapeVsShape(
         shape1Va, shape2Va, s1x, s1y, s1z, s2x, s2y, s2z, comTransform1Va, comTransform2Va, creator1Va, creator2Va, settingsVa, collectorVa, filterVa
      );
   }

   private static native void sCollideShapeVsShape(
      long var0,
      long var2,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      long var10,
      long var12,
      long var14,
      long var16,
      long var18,
      long var20,
      long var22
   );
}
