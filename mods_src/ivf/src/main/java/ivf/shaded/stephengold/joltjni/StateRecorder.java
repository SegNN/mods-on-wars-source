package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.RMat44Arg;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public class StateRecorder extends NonCopyable {
   StateRecorder() {
   }

   public boolean isValidating() {
      long recorderVa = this.va();
      return isValidating(recorderVa);
   }

   public void readBodyIdVector(BodyIdVector storeResult) {
      long recorderVa = this.va();
      long vectorVa = storeResult.va();
      readBodyIdVector(recorderVa, vectorVa);
   }

   public boolean readBoolean(boolean b) {
      long recorderVa = this.va();
      return readBoolean(recorderVa, b);
   }

   public void read(ContactSet storeResult) {
      long recorderVa = this.va();
      long setVa = storeResult.va();
      readContactSet(recorderVa, setVa);
   }

   public float readFloat(float f) {
      long recorderVa = this.va();
      return readFloat(recorderVa, f);
   }

   public int readInt(int i) {
      long recorderVa = this.va();
      return readInt(recorderVa, i);
   }

   public void readRMat44(RMat44 inOut) {
      long recorderVa = this.va();
      long matrixVa = inOut.va();
      readRMat44(recorderVa, matrixVa);
   }

   public void readRVec3(RVec3 inOut) {
      long recorderVa = this.va();
      DoubleBuffer doubleBuffer = Temporaries.doubleBuffer1.get();
      inOut.copyTo(doubleBuffer);
      readRVec3(recorderVa, doubleBuffer);
      inOut.set(doubleBuffer);
   }

   public String readString(String javaString) {
      long recorderVa = this.va();
      return readString(recorderVa, javaString);
   }

   public void readVec3(Vec3 inOut) {
      long recorderVa = this.va();
      FloatBuffer floatBuffer = Temporaries.floatBuffer1.get();
      inOut.copyTo(floatBuffer);
      readVec3(recorderVa, floatBuffer);
      inOut.set(floatBuffer);
   }

   public void setValidating(boolean setting) {
      long recorderVa = this.va();
      setValidating(recorderVa, setting);
   }

   public void write(BodyIdVector vector) {
      long recorderVa = this.va();
      long vectorVa = vector.va();
      writeBodyIdVector(recorderVa, vectorVa);
   }

   public void write(boolean b) {
      long recorderVa = this.va();
      writeBoolean(recorderVa, b);
   }

   public void write(ContactSet set) {
      long recorderVa = this.va();
      long setVa = set.va();
      writeContactSet(recorderVa, setVa);
   }

   public void write(float f) {
      long recorderVa = this.va();
      writeFloat(recorderVa, f);
   }

   public void write(int i) {
      long recorderVa = this.va();
      writeInt(recorderVa, i);
   }

   public void write(RMat44Arg matrix) {
      long recorderVa = this.va();
      long matrixVa = matrix.targetVa();
      writeRMat44(recorderVa, matrixVa);
   }

   public void write(RVec3Arg v) {
      long recorderVa = this.va();
      double xx = v.xx();
      double yy = v.yy();
      double zz = v.zz();
      writeRVec3(recorderVa, xx, yy, zz);
   }

   public void write(String javaString) {
      long recorderVa = this.va();
      writeString(recorderVa, javaString);
   }

   public void write(Vec3Arg v) {
      long recorderVa = this.va();
      float x = v.getX();
      float y = v.getY();
      float z = v.getZ();
      writeVec3(recorderVa, x, y, z);
   }

   final void setVirtualAddressAsOwner(long recorderVa) {
      Runnable freeingAction = () -> free(recorderVa);
      this.setVirtualAddress(recorderVa, freeingAction);
   }

   private static native void free(long var0);

   private static native boolean isValidating(long var0);

   private static native void readBodyIdVector(long var0, long var2);

   private static native boolean readBoolean(long var0, boolean var2);

   private static native void readContactSet(long var0, long var2);

   private static native float readFloat(long var0, float var2);

   private static native int readInt(long var0, int var2);

   private static native void readRMat44(long var0, long var2);

   private static native void readRVec3(long var0, DoubleBuffer var2);

   private static native String readString(long var0, String var2);

   private static native void readVec3(long var0, FloatBuffer var2);

   private static native void setValidating(long var0, boolean var2);

   private static native void writeBodyIdVector(long var0, long var2);

   private static native void writeBoolean(long var0, boolean var2);

   private static native void writeContactSet(long var0, long var2);

   private static native void writeFloat(long var0, float var2);

   private static native void writeInt(long var0, int var2);

   private static native void writeRMat44(long var0, long var2);

   private static native void writeRVec3(long var0, double var2, double var4, double var6);

   private static native void writeString(long var0, String var2);

   private static native void writeVec3(long var0, float var2, float var3, float var4);
}
