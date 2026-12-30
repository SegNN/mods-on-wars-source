package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.QuatArg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class RotatedTranslatedShape extends DecoratedShape {
   RotatedTranslatedShape(long shapeVa) {
      this.setVirtualAddressAsCoOwner(shapeVa);
   }

   public RotatedTranslatedShape(Vec3Arg offset, QuatArg rotation, ConstShape baseShape) {
      float offsetX = offset.getX();
      float offsetY = offset.getY();
      float offsetZ = offset.getZ();
      float rotW = rotation.getW();
      float rotX = rotation.getX();
      float rotY = rotation.getY();
      float rotZ = rotation.getZ();
      long baseShapeVa = baseShape.targetVa();
      long rtsVa = createRotatedTranslatedShape(offsetX, offsetY, offsetZ, rotX, rotY, rotZ, rotW, baseShapeVa);
      this.setVirtualAddressAsCoOwner(rtsVa);
   }

   public Vec3 getPosition() {
      long rtsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPosition(rtsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   public Quat getRotation() {
      long rtsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotation(rtsVa, storeFloats);
      return new Quat(storeFloats);
   }

   private static native long createRotatedTranslatedShape(float var0, float var1, float var2, float var3, float var4, float var5, float var6, long var7);

   private static native void getPosition(long var0, FloatBuffer var2);

   private static native void getRotation(long var0, FloatBuffer var2);
}
