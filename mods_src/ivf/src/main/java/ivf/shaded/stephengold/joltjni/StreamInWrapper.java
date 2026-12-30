package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.std.StringStream;
import java.nio.FloatBuffer;

public final class StreamInWrapper extends StreamIn {
   private JoltPhysicsObject stream;

   private StreamInWrapper(long streamVa) {
      this.setVirtualAddressAsOwner(streamVa);
   }

   public StreamInWrapper(StringStream data) {
      this.stream = data;
      long dataVa = data.va();
      long streamVa = createFromStringStream(dataVa);
      this.setVirtualAddressAsOwner(streamVa);
   }

   public static native int app();

   public static native int ate();

   public static native int binary();

   public static native int in();

   public boolean isEof() {
      long streamVa = this.va();
      return isEof(streamVa);
   }

   public static StreamInWrapper open(String fileName, int streamMode) {
      long streamVa = createStreamInWrapper(fileName, streamMode);
      StreamInWrapper result;
      if (streamVa == 0L) {
         result = null;
      } else {
         result = new StreamInWrapper(streamVa);
      }

      return result;
   }

   public void readFloat3(Float3 storeFloats) {
      long streamVa = this.va();
      FloatBuffer buffer = Temporaries.floatBuffer1.get();
      readFloat3(streamVa, buffer);
      storeFloats.set(buffer);
   }

   public void readFloat3Array(Float3[] storeFloats) {
      long streamVa = this.va();
      FloatBuffer data = Temporaries.floatBuffer1.get();

      for (int i = 0; i < storeFloats.length; i++) {
         readFloat3(streamVa, data);
         Float3 f3 = storeFloats[i];
         if (f3 == null) {
            f3 = new Float3();
            storeFloats[i] = f3;
         }

         f3.set(data);
      }
   }

   public void readHairSkinWeights(HairSkinWeight[] storeResult) {
      long streamVa = this.va();

      for (int i = 0; i < storeResult.length; i++) {
         HairSkinWeight weight = storeResult[i];
         if (weight == null) {
            weight = new HairSkinWeight();
            storeResult[i] = weight;
         }

         long storeWeightVa = weight.va();
         readHairSkinWeight(streamVa, storeWeightVa);
      }
   }

   public void readIndexedTriangles(IndexedTriangleNoMaterial[] storeResult) {
      long streamVa = this.va();

      for (int i = 0; i < storeResult.length; i++) {
         IndexedTriangleNoMaterial triangle = storeResult[i];
         if (triangle == null) {
            triangle = new IndexedTriangleNoMaterial();
            storeResult[i] = triangle;
         }

         long storeTriangleVa = triangle.va();
         readTriangle(streamVa, storeTriangleVa);
      }
   }

   @Override
   public int readInt() {
      long streamVa = this.va();
      return readInt(streamVa);
   }

   public void readMatrices(Mat44[] storeResult) {
      long streamVa = this.va();

      for (int i = 0; i < storeResult.length; i++) {
         Mat44 matrix = storeResult[i];
         if (matrix == null) {
            matrix = new Mat44();
            storeResult[i] = matrix;
         }

         long storeMatrixVa = matrix.va();
         readMat44(streamVa, storeMatrixVa);
      }
   }

   public void readSkinWeights(SkinWeight[] storeResult) {
      long streamVa = this.va();

      for (int i = 0; i < storeResult.length; i++) {
         SkinWeight skinWeight = storeResult[i];
         if (skinWeight == null) {
            skinWeight = new SkinWeight();
            storeResult[i] = skinWeight;
         }

         long storeWeightVa = skinWeight.va();
         readSkinWeight(streamVa, storeWeightVa);
      }
   }

   public void readVec3(Vec3 storeVec) {
      long streamVa = this.va();
      FloatBuffer buffer = Temporaries.floatBuffer1.get();
      readFloat3(streamVa, buffer);
      storeVec.set(buffer);
   }

   public static native int out();

   public static native int trunc();

   private static native long createFromStringStream(long var0);

   private static native long createStreamInWrapper(String var0, int var1);

   private static native boolean isEof(long var0);

   private static native void readFloat3(long var0, FloatBuffer var2);

   private static native void readHairSkinWeight(long var0, long var2);

   private static native int readInt(long var0);

   private static native void readMat44(long var0, long var2);

   private static native void readSkinWeight(long var0, long var2);

   private static native void readTriangle(long var0, long var2);
}
