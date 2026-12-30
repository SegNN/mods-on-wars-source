package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EResult;
import ivf.shaded.stephengold.joltjni.readonly.ConstChbFace;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;
import java.nio.LongBuffer;
import java.util.Collection;

public class ConvexHullBuilder extends NonCopyable {
   public ConvexHullBuilder(Collection<?> points) {
      int numPoints = points.size();
      int numFloats = 3 * numPoints;
      FloatBuffer pointBuffer = Jolt.newDirectFloatBuffer(numFloats);

      for (Object element : points) {
         Vec3Arg point = (Vec3Arg)element;
         point.put(pointBuffer);
      }

      long builderVa = create(pointBuffer);
      this.setVirtualAddress(builderVa, () -> free(builderVa));
   }

   public void determineMaxError(ChbFace[] storeFaceWithMaxError, float[] storeMaxError, int[] storePositionIndex, float[] storeCoplanarDistance) {
      long builderVa = this.va();
      LongBuffer storeFaceVa = Temporaries.longBuffer1.get();
      determineMaxError(builderVa, storeFaceVa, storeMaxError, storePositionIndex, storeCoplanarDistance);
      long faceVa = storeFaceVa.get(0);
      if (faceVa == 0L) {
         storeFaceWithMaxError[0] = null;
      } else {
         ChbFace face = new ChbFace(this, faceVa);
         storeFaceWithMaxError[0] = face;
      }
   }

   public void getCenterOfMassAndVolume(Vec3 storeCom, float[] storeVolume) {
      long builderVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getCenterOfMassAndVolume(builderVa, storeFloats);
      storeCom.set(storeFloats);
      storeVolume[0] = storeFloats.get(3);
   }

   public ConstChbFace[] getFaces() {
      long builderVa = this.va();
      int numFaces = countFaces(builderVa);
      long[] storeVas = new long[numFaces];
      getFaces(builderVa, storeVas);
      ChbFace[] result = new ChbFace[numFaces];

      for (int i = 0; i < numFaces; i++) {
         long faceVa = storeVas[i];
         result[i] = new ChbFace(this, faceVa);
      }

      return result;
   }

   public EResult initialize(int maxVertices, float tolerance, String[] storeMessage) {
      long builderVa = this.va();
      int ordinal = initialize(builderVa, maxVertices, tolerance, storeMessage);
      return EResult.values()[ordinal];
   }

   private static native int countFaces(long var0);

   private static native long create(FloatBuffer var0);

   private static native void determineMaxError(long var0, LongBuffer var2, float[] var3, int[] var4, float[] var5);

   private static native void free(long var0);

   private static native void getCenterOfMassAndVolume(long var0, FloatBuffer var2);

   private static native void getFaces(long var0, long[] var2);

   private static native int initialize(long var0, int var2, float var3, String[] var4);
}
