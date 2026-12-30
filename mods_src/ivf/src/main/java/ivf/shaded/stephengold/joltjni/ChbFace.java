package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstChbFace;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;

public class ChbFace extends NonCopyable implements ConstChbFace {
   ChbFace(JoltPhysicsObject container, long faceVa) {
      super(container, faceVa);
   }

   @Override
   public Vec3 getCentroid() {
      long faceVa = this.va();
      float[] storeFloats = new float[3];
      getCentroid(faceVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public ChbEdge getFirstEdge() {
      long faceVa = this.va();
      long edgeVa = getFirstEdge(faceVa);
      ChbEdge result;
      if (edgeVa == 0L) {
         result = null;
      } else {
         JoltPhysicsObject container = this.getContainingObject();
         result = new ChbEdge(container, edgeVa);
      }

      return result;
   }

   @Override
   public Vec3 getNormal() {
      long faceVa = this.va();
      float[] storeFloats = new float[3];
      getNormal(faceVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public boolean isFacing(Vec3Arg point) {
      long faceVa = this.va();
      float x = point.getX();
      float y = point.getY();
      float z = point.getZ();
      return isFacing(faceVa, x, y, z);
   }

   private static native void getCentroid(long var0, float[] var2);

   private static native long getFirstEdge(long var0);

   private static native void getNormal(long var0, float[] var2);

   private static native boolean isFacing(long var0, float var2, float var3, float var4);
}
