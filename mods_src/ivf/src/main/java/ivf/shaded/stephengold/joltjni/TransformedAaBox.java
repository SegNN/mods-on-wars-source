package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstAaBox;
import ivf.shaded.stephengold.joltjni.readonly.Mat44Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class TransformedAaBox extends TransformedConvexObject {
   public TransformedAaBox(Mat44Arg transform, ConstAaBox box) {
      long transformVa = transform.targetVa();
      long boxVa = box.targetVa();
      long objectVa = create(transformVa, boxVa);
      this.setVirtualAddress(objectVa, () -> free(objectVa));
   }

   @Override
   public Vec3 getSupport(Vec3Arg direction) {
      long objectVa = this.va();
      FloatBuffer floatBuffer = Temporaries.floatBuffer1.get();
      direction.copyTo(floatBuffer);
      getSupport(objectVa, floatBuffer);
      return new Vec3(floatBuffer);
   }

   @Override
   public Mat44 getTransform() {
      long objectVa = this.va();
      long resultVa = getTransform(objectVa);
      return new Mat44(resultVa, true);
   }

   private static native long create(long var0, long var2);

   private static native void free(long var0);

   private static native void getSupport(long var0, FloatBuffer var2);

   private static native long getTransform(long var0);
}
