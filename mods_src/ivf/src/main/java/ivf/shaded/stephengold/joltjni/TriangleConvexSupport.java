package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public final class TriangleConvexSupport extends JoltPhysicsObject {
   public TriangleConvexSupport(TriangleConvexSupport original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public TriangleConvexSupport(Vec3Arg v1, Vec3Arg v2, Vec3Arg v3) {
      float v1x = v1.getX();
      float v1y = v1.getY();
      float v1z = v1.getZ();
      float v2x = v2.getX();
      float v2y = v2.getY();
      float v2z = v2.getZ();
      float v3x = v3.getX();
      float v3y = v3.getY();
      float v3z = v3.getZ();
      long triangleVa = create(v1x, v1y, v1z, v2x, v2y, v2z, v3x, v3y, v3z);
      this.setVirtualAddress(triangleVa, () -> free(triangleVa));
   }

   public Vec3 getV1() {
      long triangleVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getVertex(triangleVa, 0, storeFloats);
      return new Vec3(storeFloats);
   }

   public Vec3 getV2() {
      long triangleVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getVertex(triangleVa, 1, storeFloats);
      return new Vec3(storeFloats);
   }

   public Vec3 getV3() {
      long triangleVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getVertex(triangleVa, 2, storeFloats);
      return new Vec3(storeFloats);
   }

   public void set(TriangleConvexSupport source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long create(float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8);

   private static native void free(long var0);

   private static native void getVertex(long var0, int var2, FloatBuffer var3);
}
