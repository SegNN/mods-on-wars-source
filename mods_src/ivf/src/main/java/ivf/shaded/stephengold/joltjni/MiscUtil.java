package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstBody;
import ivf.shaded.stephengold.joltjni.readonly.ConstContactManifold;
import ivf.shaded.stephengold.joltjni.readonly.QuatArg;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

public final class MiscUtil {
   private MiscUtil() {
   }

   public static void estimateCollisionResponse(
      ConstBody body1, ConstBody body2, ConstContactManifold manifold, CollisionEstimationResult storeResult, float combinedFriction, float combinedRestitution
   ) {
      estimateCollisionResponse(body1, body2, manifold, storeResult, combinedFriction, combinedRestitution, 1.0F);
   }

   public static void estimateCollisionResponse(
      ConstBody body1,
      ConstBody body2,
      ConstContactManifold manifold,
      CollisionEstimationResult storeResult,
      float combinedFriction,
      float combinedRestitution,
      float minVelocity
   ) {
      estimateCollisionResponse(body1, body2, manifold, storeResult, combinedFriction, combinedRestitution, minVelocity, 10);
   }

   public static void estimateCollisionResponse(
      ConstBody body1,
      ConstBody body2,
      ConstContactManifold manifold,
      CollisionEstimationResult storeResult,
      float combinedFriction,
      float combinedRestitution,
      float minVelocity,
      int numIterations
   ) {
      long body1Va = body1.targetVa();
      long body2Va = body2.targetVa();
      long manifoldVa = manifold.targetVa();
      long resultVa = storeResult.va();
      estimateCollisionResponse(body1Va, body2Va, manifoldVa, resultVa, combinedFriction, combinedRestitution, minVelocity, numIterations);
   }

   public static native long hashBytes(long var0, int var2);

   public static long hashBytes(QuatArg quaternion, long oldHash) {
      float qw = quaternion.getW();
      float qx = quaternion.getX();
      float qy = quaternion.getY();
      float qz = quaternion.getZ();
      return hashBytes(qx, qy, qz, qw, oldHash);
   }

   public static long hashBytes(RVec3Arg vector, long oldHash) {
      double xx = vector.xx();
      double yy = vector.yy();
      double zz = vector.zz();
      return hashBytes(xx, yy, zz, oldHash);
   }

   public static native long hashCombine(long var0, int var2);

   public static native long hashCombine(long var0, long var2);

   public static long hashCombine(long oldHash, RVec3Arg vector) {
      double xx = vector.xx();
      double yy = vector.yy();
      double zz = vector.zz();
      return hashCombineRVec3(oldHash, xx, yy, zz);
   }

   public static long hashCombine(long oldHash, Vec3Arg vector) {
      float x = vector.getX();
      float y = vector.getY();
      float z = vector.getZ();
      return hashCombineVec3(oldHash, x, y, z);
   }

   public static Set<Class<?>> listClasses(String packageName) {
      ClassLoader loader = Jolt.class.getClassLoader();
      String resourcePath = packageName.replaceAll("[.]", "/");
      InputStream stream = loader.getResourceAsStream(resourcePath);
      if (stream == null) {
         System.err.println("resourcePath = " + resourcePath);
         System.exit(1);
      }

      InputStreamReader isr = new InputStreamReader(stream, StandardCharsets.UTF_8);
      BufferedReader reader = new BufferedReader(isr);
      Set<Class<?>> result = new HashSet<>();

      while (true) {
         try {
            String line = reader.readLine();
            if (line == null) {
               return result;
            }

            if (line.endsWith(".class")) {
               int dotPos = line.lastIndexOf(46);
               String className = line.substring(0, dotPos);

               try {
                  Class<?> clas = Class.forName(packageName + "." + className);
                  result.add(clas);
               } catch (ClassNotFoundException var11) {
                  System.err.println("className = " + className);
                  System.exit(0);
               }
            }
         } catch (IOException var12) {
            throw new RuntimeException(var12);
         }
      }
   }

   public static native float perlinNoise3(float var0, float var1, float var2, int var3, int var4, int var5);

   public static float rayAaBox(Vec3Arg rayOrigin, RayInvDirection invDirection, Vec3Arg minimum, Vec3Arg maximum) {
      float originX = rayOrigin.getX();
      float originY = rayOrigin.getY();
      float originZ = rayOrigin.getZ();
      long invDirVa = invDirection.va();
      float minX = minimum.getX();
      float minY = minimum.getY();
      float minZ = minimum.getZ();
      float maxX = maximum.getX();
      float maxY = maximum.getY();
      float maxZ = maximum.getZ();
      return rayAaBox(originX, originY, originZ, invDirVa, minX, minY, minZ, maxX, maxY, maxZ);
   }

   public static boolean rayAaBoxHits(Vec3Arg startLocation, Vec3Arg offset, Vec3Arg minimum, Vec3Arg maximum) {
      float startX = startLocation.getX();
      float startY = startLocation.getY();
      float startZ = startLocation.getZ();
      float offsetX = offset.getX();
      float offsetY = offset.getY();
      float offsetZ = offset.getZ();
      float minX = minimum.getX();
      float minY = minimum.getY();
      float minZ = minimum.getZ();
      float maxX = maximum.getX();
      float maxY = maximum.getY();
      float maxZ = maximum.getZ();
      return rayAaBoxHits(startX, startY, startZ, offsetX, offsetY, offsetZ, minX, minY, minZ, maxX, maxY, maxZ);
   }

   public static float rayCapsule(Vec3Arg rayOrigin, Vec3Arg rayDirection, float capsuleHalfHeight, float capsuleRadius) {
      float originX = rayOrigin.getX();
      float originY = rayOrigin.getY();
      float originZ = rayOrigin.getZ();
      float directionX = rayDirection.getX();
      float directionY = rayDirection.getY();
      float directionZ = rayDirection.getZ();
      return rayCapsule(originX, originY, originZ, directionX, directionY, directionZ, capsuleHalfHeight, capsuleRadius);
   }

   public static float rayCylinder(Vec3Arg rayOrigin, Vec3Arg rayDirection, float cylinderRadius) {
      float originX = rayOrigin.getX();
      float originY = rayOrigin.getY();
      float originZ = rayOrigin.getZ();
      float directionX = rayDirection.getX();
      float directionY = rayDirection.getY();
      float directionZ = rayDirection.getZ();
      return rayInfiniteCylinder(originX, originY, originZ, directionX, directionY, directionZ, cylinderRadius);
   }

   public static float rayCylinder(Vec3Arg rayOrigin, Vec3Arg rayDirection, float cylinderHalfHeight, float cylinderRadius) {
      float originX = rayOrigin.getX();
      float originY = rayOrigin.getY();
      float originZ = rayOrigin.getZ();
      float directionX = rayDirection.getX();
      float directionY = rayDirection.getY();
      float directionZ = rayDirection.getZ();
      return rayFiniteCylinder(originX, originY, originZ, directionX, directionY, directionZ, cylinderHalfHeight, cylinderRadius);
   }

   public static float raySphere(Vec3Arg rayOrigin, Vec3Arg rayDirection, Vec3Arg sphereCenter, float sphereRadius) {
      float originX = rayOrigin.getX();
      float originY = rayOrigin.getY();
      float originZ = rayOrigin.getZ();
      float directionX = rayDirection.getX();
      float directionY = rayDirection.getY();
      float directionZ = rayDirection.getZ();
      float centerX = sphereCenter.getX();
      float centerY = sphereCenter.getY();
      float centerZ = sphereCenter.getZ();
      return raySphere(originX, originY, originZ, directionX, directionY, directionZ, centerX, centerY, centerZ, sphereRadius);
   }

   public static float rayTriangle(Vec3Arg rayOrigin, Vec3Arg rayDirection, Vec3Arg v0, Vec3Arg v1, Vec3Arg v2) {
      float originX = rayOrigin.getX();
      float originY = rayOrigin.getY();
      float originZ = rayOrigin.getZ();
      float directionX = rayDirection.getX();
      float directionY = rayDirection.getY();
      float directionZ = rayDirection.getZ();
      float v0x = v0.getX();
      float v0y = v0.getY();
      float v0z = v0.getZ();
      float v1x = v1.getX();
      float v1y = v1.getY();
      float v1z = v1.getZ();
      float v2x = v2.getX();
      float v2y = v2.getY();
      float v2z = v2.getZ();
      return rayTriangle(originX, originY, originZ, directionX, directionY, directionZ, v0x, v0y, v0z, v1x, v1y, v1z, v2x, v2y, v2z);
   }

   public static void sSetNextCharacterId() {
      sSetNextCharacterId(1);
   }

   public static native void sSetNextCharacterId(int var0);

   private static native void estimateCollisionResponse(long var0, long var2, long var4, long var6, float var8, float var9, float var10, int var11);

   private static native long hashBytes(double var0, double var2, double var4, long var6);

   private static native long hashBytes(float var0, float var1, float var2, float var3, long var4);

   private static native long hashCombineRVec3(long var0, double var2, double var4, double var6);

   private static native long hashCombineVec3(long var0, float var2, float var3, float var4);

   private static native float rayAaBox(float var0, float var1, float var2, long var3, float var5, float var6, float var7, float var8, float var9, float var10);

   private static native boolean rayAaBoxHits(
      float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10, float var11
   );

   private static native float rayCapsule(float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7);

   private static native float rayFiniteCylinder(float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7);

   private static native float rayInfiniteCylinder(float var0, float var1, float var2, float var3, float var4, float var5, float var6);

   private static native float raySphere(float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9);

   private static native float rayTriangle(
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
      float var12,
      float var13,
      float var14
   );
}
