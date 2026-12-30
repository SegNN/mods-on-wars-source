package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class OffsetCenterOfMassShape extends DecoratedShape {
   public OffsetCenterOfMassShape(ConstShape baseShape, float offsetX, float offsetY, float offsetZ) {
      long baseShapeVa = baseShape.targetVa();
      long ocomShapeVa = createShape(baseShapeVa, offsetX, offsetY, offsetZ);
      this.setVirtualAddressAsCoOwner(ocomShapeVa);
   }

   public OffsetCenterOfMassShape(ConstShape baseShape, Vec3Arg offset) {
      float offsetX = offset.getX();
      float offsetY = offset.getY();
      float offsetZ = offset.getZ();
      long baseShapeVa = baseShape.targetVa();
      long ocomShapeVa = createShape(baseShapeVa, offsetX, offsetY, offsetZ);
      this.setVirtualAddressAsCoOwner(ocomShapeVa);
   }

   OffsetCenterOfMassShape(long ocomShapeVa) {
      this.setVirtualAddressAsCoOwner(ocomShapeVa);
   }

   public Vec3 getOffset() {
      long ocomShapeVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getOffset(ocomShapeVa, storeFloats);
      return new Vec3(storeFloats);
   }

   private static native long createShape(long var0, float var2, float var3, float var4);

   private static native void getOffset(long var0, FloatBuffer var2);
}
