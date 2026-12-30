package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class ScaledShape extends DecoratedShape {
   public ScaledShape(ConstShape baseShape, float scaleX, float scaleY, float scaleZ) {
      long baseShapeVa = baseShape.targetVa();
      long scaledShapeVa = createScaledShape(baseShapeVa, scaleX, scaleY, scaleZ);
      this.setVirtualAddressAsCoOwner(scaledShapeVa);
   }

   public ScaledShape(ConstShape baseShape, Vec3Arg scaleFactors) {
      long baseShapeVa = baseShape.targetVa();
      float scaleX = scaleFactors.getX();
      float scaleY = scaleFactors.getY();
      float scaleZ = scaleFactors.getZ();
      long scaledShapeVa = createScaledShape(baseShapeVa, scaleX, scaleY, scaleZ);
      this.setVirtualAddressAsCoOwner(scaledShapeVa);
   }

   ScaledShape(long shapeVa) {
      this.setVirtualAddressAsCoOwner(shapeVa);
   }

   public Vec3 getScale() {
      long scaledVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getScale(scaledVa, storeFloats);
      return new Vec3(storeFloats);
   }

   private static native long createScaledShape(long var0, float var2, float var3, float var4);

   private static native void getScale(long var0, FloatBuffer var2);
}
