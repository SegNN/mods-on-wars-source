package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public final class ClosestPoint {
   private ClosestPoint() {
   }

   public static boolean getBaryCentricCoordinates(Vec3Arg a, Vec3Arg b, float[] storeUv) {
      float ax = a.getX();
      float ay = a.getY();
      float az = a.getZ();
      float bx = b.getX();
      float by = b.getY();
      float bz = b.getZ();
      return getBaryCentricCoordinates2(ax, ay, az, bx, by, bz, storeUv);
   }

   public static boolean getBaryCentricCoordinates(Vec3Arg a, Vec3Arg b, Vec3Arg c, float[] storeUvw) {
      float ax = a.getX();
      float ay = a.getY();
      float az = a.getZ();
      float bx = b.getX();
      float by = b.getY();
      float bz = b.getZ();
      float cx = c.getX();
      float cy = c.getY();
      float cz = c.getZ();
      return getBaryCentricCoordinates3(ax, ay, az, bx, by, bz, cx, cy, cz, storeUvw);
   }

   public static Vec3 getClosestPointOnLine(Vec3Arg a, Vec3Arg b, int[] storeSet) {
      float ax = a.getX();
      float ay = a.getY();
      float az = a.getZ();
      float bx = b.getX();
      float by = b.getY();
      float bz = b.getZ();
      FloatBuffer storePoint = Temporaries.floatBuffer1.get();
      getClosestPointOnLine(ax, ay, az, bx, by, bz, storeSet, storePoint);
      return new Vec3(storePoint);
   }

   public static Vec3 getClosestPointOnTetrahedron(Vec3Arg a, Vec3Arg b, Vec3Arg c, Vec3Arg d, int[] storeSet) {
      float ax = a.getX();
      float ay = a.getY();
      float az = a.getZ();
      float bx = b.getX();
      float by = b.getY();
      float bz = b.getZ();
      float cx = c.getX();
      float cy = c.getY();
      float cz = c.getZ();
      float dx = d.getX();
      float dy = d.getY();
      float dz = d.getZ();
      FloatBuffer storePoint = Temporaries.floatBuffer1.get();
      getClosestPointOnTetrahedron(ax, ay, az, bx, by, bz, cx, cy, cz, dx, dy, dz, storeSet, storePoint);
      return new Vec3(storePoint);
   }

   public static Vec3 getClosestPointOnTriangle(Vec3Arg a, Vec3Arg b, Vec3Arg c, int[] storeSet) {
      float ax = a.getX();
      float ay = a.getY();
      float az = a.getZ();
      float bx = b.getX();
      float by = b.getY();
      float bz = b.getZ();
      float cx = c.getX();
      float cy = c.getY();
      float cz = c.getZ();
      FloatBuffer storePoint = Temporaries.floatBuffer1.get();
      getClosestPointOnTriangle(ax, ay, az, bx, by, bz, cx, cy, cz, storeSet, storePoint);
      return new Vec3(storePoint);
   }

   private static native boolean getBaryCentricCoordinates2(float var0, float var1, float var2, float var3, float var4, float var5, float[] var6);

   private static native boolean getBaryCentricCoordinates3(
      float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float[] var9
   );

   private static native void getClosestPointOnLine(float var0, float var1, float var2, float var3, float var4, float var5, int[] var6, FloatBuffer var7);

   private static native void getClosestPointOnTetrahedron(
      float var0,
      float var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      int[] var12,
      FloatBuffer var13
   );

   private static native void getClosestPointOnTriangle(
      float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, int[] var9, FloatBuffer var10
   );
}
