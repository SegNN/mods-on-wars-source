package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;

public class PointConvexSupport extends JoltPhysicsObject {
   public PointConvexSupport(Vec3Arg location) {
      float x = location.getX();
      float y = location.getY();
      float z = location.getZ();
      long pointVa = create(x, y, z);
      this.setVirtualAddress(pointVa, () -> free(pointVa));
   }

   private static native long create(float var0, float var1, float var2);

   private static native void free(long var0);
}
