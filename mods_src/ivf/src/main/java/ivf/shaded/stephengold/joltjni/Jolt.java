package ivf.shaded.stephengold.joltjni;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.nio.ShortBuffer;

public final class Jolt {
   public static final int cBroadPhaseLayerInvalid = 255;
   public static final float cDefaultConvexRadius = 0.05F;
   public static final int cEmptySubShapeId = -1;
   public static final int cInvalidBodyId = -1;
   public static final int cInvalidCharacterId = -1;
   public static final int cMaxPhysicsBarriers = 8;
   public static final int cMaxPhysicsJobs = 2048;
   public static final int cObjectLayerInvalid = 65535;
   public static final int SWIZZLE_X = 0;
   public static final int SWIZZLE_Y = 1;
   public static final int SWIZZLE_Z = 2;
   public static final Object nullptr = null;

   private Jolt() {
   }

   public static native String buildType();

   public static native int countDeletes();

   public static native int countNews();

   public static native void destroyFactory();

   public static native void detLog(String var0);

   public static native long getAssertCallback();

   public static native String getConfigurationString();

   public static native boolean implementsComputeCpu();

   public static native boolean implementsComputeDx12();

   public static native boolean implementsComputeMtl();

   public static native boolean implementsComputeVk();

   public static native boolean implementsCrossPlatformDeterminism();

   public static native boolean implementsDebugRendering();

   public static native boolean implementsDeterminismLog();

   public static native void installAndroidTraceCallback(int var0, String var1);

   public static native void installAssertCallback(long var0);

   public static native void installCerrTraceCallback();

   public static native void installCrashAssertCallback();

   public static native void installDefaultAssertCallback();

   public static native void installDefaultTraceCallback();

   public static native void installIgnoreAssertCallback();

   public static native void installJavaTraceCallback(PrintStream var0);

   public static native void installTraceAssertCallback();

   public static native boolean isDoublePrecision();

   public static ByteBuffer loadResourceAsBytes(String resourceName) {
      InputStream inputStream = Jolt.class.getResourceAsStream(resourceName);
      if (inputStream == null) {
         throw new RuntimeException("resource not found:  " + resourceName);
      } else {
         int totalBytes = 0;
         byte[] tmpArray = new byte[4096];

         try {
            while (true) {
               int numBytesRead = inputStream.read(tmpArray);
               if (numBytesRead < 0) {
                  inputStream.close();
                  break;
               }

               totalBytes += numBytesRead;
            }
         } catch (IOException var9) {
            throw new RuntimeException("failed to read resource " + resourceName);
         }

         ByteBuffer result = newDirectByteBuffer(totalBytes);
         inputStream = Jolt.class.getResourceAsStream(resourceName);
         if (inputStream == null) {
            throw new RuntimeException("resource not found:  " + resourceName);
         } else {
            try {
               while (true) {
                  int numBytesRead = inputStream.read(tmpArray);
                  if (numBytesRead < 0) {
                     inputStream.close();
                     break;
                  }

                  if (numBytesRead == tmpArray.length) {
                     result.put(tmpArray);
                  } else {
                     for (int i = 0; i < numBytesRead; i++) {
                        byte b = tmpArray[i];
                        result.put(b);
                     }
                  }
               }
            } catch (IOException var8) {
               throw new RuntimeException("failed to read resource " + resourceName);
            }

            result.flip();
            return result;
         }
      }
   }

   public static ByteBuffer newDirectByteBuffer(int numBytes) {
      ByteBuffer result = ByteBuffer.allocateDirect(numBytes);
      result.order(ByteOrder.nativeOrder());

      assert result.capacity() == numBytes : result.capacity();

      assert result.isDirect();

      assert result.limit() == numBytes : result.limit();

      assert result.position() == 0 : result.position();

      return result;
   }

   public static DoubleBuffer newDirectDoubleBuffer(int numDoubles) {
      ByteBuffer byteBuffer = ByteBuffer.allocateDirect(numDoubles * 8);
      byteBuffer.order(ByteOrder.nativeOrder());
      DoubleBuffer result = byteBuffer.asDoubleBuffer();

      assert result.capacity() == numDoubles : result.capacity();

      assert result.isDirect();

      assert result.limit() == numDoubles : result.limit();

      assert result.position() == 0 : result.position();

      return result;
   }

   public static FloatBuffer newDirectFloatBuffer(int numFloats) {
      ByteBuffer byteBuffer = ByteBuffer.allocateDirect(numFloats * 4);
      byteBuffer.order(ByteOrder.nativeOrder());
      FloatBuffer result = byteBuffer.asFloatBuffer();

      assert result.capacity() == numFloats : result.capacity();

      assert result.isDirect();

      assert result.limit() == numFloats : result.limit();

      assert result.position() == 0 : result.position();

      return result;
   }

   public static IntBuffer newDirectIntBuffer(int numInts) {
      ByteBuffer byteBuffer = ByteBuffer.allocateDirect(numInts * 4);
      byteBuffer.order(ByteOrder.nativeOrder());
      IntBuffer result = byteBuffer.asIntBuffer();

      assert result.capacity() == numInts : result.capacity();

      assert result.isDirect();

      assert result.limit() == numInts : result.limit();

      assert result.position() == 0 : result.position();

      return result;
   }

   public static LongBuffer newDirectLongBuffer(int numLongs) {
      ByteBuffer byteBuffer = ByteBuffer.allocateDirect(numLongs * 8);
      byteBuffer.order(ByteOrder.nativeOrder());
      LongBuffer result = byteBuffer.asLongBuffer();

      assert result.capacity() == numLongs : result.capacity();

      assert result.isDirect();

      assert result.limit() == numLongs : result.limit();

      assert result.position() == 0 : result.position();

      return result;
   }

   public static ShortBuffer newDirectShortBuffer(int numShorts) {
      ByteBuffer byteBuffer = ByteBuffer.allocateDirect(numShorts * 2);
      byteBuffer.order(ByteOrder.nativeOrder());
      ShortBuffer result = byteBuffer.asShortBuffer();

      assert result.capacity() == numShorts : result.capacity();

      assert result.isDirect();

      assert result.limit() == numShorts : result.limit();

      assert result.position() == 0 : result.position();

      return result;
   }

   public static native boolean newFactory();

   public static native void profileDump(String var0);

   public static native void profileEnd();

   public static native void profileNextFrame();

   public static native void profileStart(String var0);

   public static native void registerCustomAllocator(long var0, long var2, long var4, long var6, long var8);

   public static native void registerDefaultAllocator();

   public static native void registerHair();

   public static native void registerTypes();

   public static native void setTraceAllocations(boolean var0);

   public static native boolean supportsObjectStream();

   public static native void test000(String... var0);

   public static native void unregisterTypes();

   public static native String versionString();
}
