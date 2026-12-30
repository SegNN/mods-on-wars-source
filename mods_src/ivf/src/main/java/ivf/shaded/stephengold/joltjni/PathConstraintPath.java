package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstPathConstraintPath;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public class PathConstraintPath extends SerializableObject implements ConstPathConstraintPath {
   PathConstraintPath() {
   }

   static PathConstraintPath newPath(long pathVa) {
      if (pathVa == 0L) {
         return null;
      } else {
         long rttiVa = SerializableObject.getRtti(pathVa);
         String typeName = Rtti.getName(rttiVa);
         byte var7 = -1;
         switch (typeName.hashCode()) {
            case 782192731:
               if (typeName.equals("PathConstraintPathHermite")) {
                  var7 = 0;
               }
            default:
               switch (var7) {
                  case 0:
                     PathConstraintPath result = new PathConstraintPathHermite(pathVa);
                     return result;
                  default:
                     throw new IllegalArgumentException("typeName = " + typeName);
               }
         }
      }
   }

   public void setIsLooping(boolean setting) {
      long pathVa = this.va();
      setIsLooping(pathVa, setting);
   }

   public static PathResult sRestoreFromBinaryState(StreamIn stream) {
      long streamVa = stream.va();
      long resultVa = sRestoreFromBinaryState(streamVa);
      return new PathResult(resultVa, true);
   }

   protected final void setVirtualAddressAsCoOwner(long pathVa) {
      long refVa = toRef(pathVa);
      Runnable freeingAction = () -> PathConstraintPathRef.free(refVa);
      this.setVirtualAddress(pathVa, freeingAction);
   }

   @Override
   public float getClosestPoint(Vec3Arg location, float fractionHint) {
      long pathVa = this.va();
      float x = location.getX();
      float y = location.getY();
      float z = location.getZ();
      return getClosestPoint(pathVa, x, y, z, fractionHint);
   }

   @Override
   public float getPathMaxFraction() {
      long pathVa = this.va();
      return getPathMaxFraction(pathVa);
   }

   @Override
   public void getPointOnPath(float amount, Vec3 storeLocation, Vec3 storeTangent, Vec3 storeNormal, Vec3 storeBinormal) {
      long pathVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPointOnPath(pathVa, amount, storeFloats);
      storeLocation.set(storeFloats);
      storeTangent.set(storeFloats, 3);
      storeNormal.set(storeFloats, 6);
      storeBinormal.set(storeFloats, 9);
   }

   @Override
   public boolean isLooping() {
      long pathVa = this.va();
      return isLooping(pathVa);
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long pathVa = this.va();
      long streamVa = stream.va();
      saveBinaryState(pathVa, streamVa);
   }

   @Override
   public int getRefCount() {
      long pathVa = this.va();
      return getRefCount(pathVa);
   }

   @Override
   public void setEmbedded() {
      long pathVa = this.va();
      setEmbedded(pathVa);
   }

   public PathConstraintPathRef toRef() {
      long pathVa = this.va();
      long copyVa = toRef(pathVa);
      return new PathConstraintPathRef(copyVa, this);
   }

   private static native float getClosestPoint(long var0, float var2, float var3, float var4, float var5);

   private static native float getPathMaxFraction(long var0);

   private static native void getPointOnPath(long var0, float var2, FloatBuffer var3);

   private static native int getRefCount(long var0);

   private static native boolean isLooping(long var0);

   private static native void saveBinaryState(long var0, long var2);

   private static native void setEmbedded(long var0);

   private static native void setIsLooping(long var0, boolean var2);

   private static native long sRestoreFromBinaryState(long var0);

   private static native long toRef(long var0);
}
