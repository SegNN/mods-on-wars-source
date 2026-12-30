package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class AddConvexRadiusSupport extends JoltPhysicsObject {
   public AddConvexRadiusSupport(Support support, float convexRadius) {
      long supportVa = support.va();
      long addVa = create(supportVa, convexRadius);
      this.setVirtualAddress(addVa, () -> free(addVa));
   }

   public Vec3 getSupport(Vec3Arg direction) {
      long addVa = this.va();
      float dx = direction.getX();
      float dy = direction.getY();
      float dz = direction.getZ();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSupport(addVa, dx, dy, dz, storeFloats);
      return new Vec3(storeFloats);
   }

   private static native long create(long var0, float var2);

   private static native void free(long var0);

   private static native void getSupport(long var0, float var2, float var3, float var4, FloatBuffer var5);
}
