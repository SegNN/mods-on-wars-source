package ivf.shaded.stephengold.joltjni.vhacd;

import ivf.shaded.stephengold.joltjni.JoltPhysicsObject;
import java.util.Objects;

public class Parameters extends JoltPhysicsObject {
   private boolean enableDebugOutput;

   public Parameters() {
      long parametersVa = createDefault();
      this.setVirtualAddress(parametersVa, () -> free(parametersVa));
   }

   public Parameters(Parameters original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
      this.enableDebugOutput = original.isDebugOutputEnabled();
   }

   public boolean getAsyncAcd() {
      long parametersVa = this.va();
      return getAsyncAcd(parametersVa);
   }

   public FillMode getFillMode() {
      long parametersVa = this.va();
      int ordinal = getFillMode(parametersVa);
      return FillMode.values()[ordinal];
   }

   public boolean getFindBestPlane() {
      long parametersVa = this.va();
      return getFindBestPlane(parametersVa);
   }

   public int getMaxConvexHulls() {
      long parametersVa = this.va();
      return getMaxConvexHulls(parametersVa);
   }

   public int getMaxNumVerticesPerCh() {
      long parametersVa = this.va();
      return getMaxNumVerticesPerCh(parametersVa);
   }

   public int getMaxRecursionDepth() {
      long parametersVa = this.va();
      return getMaxRecursionDepth(parametersVa);
   }

   public int getMinEdgeLength() {
      long parametersVa = this.va();
      return getMinEdgeLength(parametersVa);
   }

   public double getMinimumVolumePercentErrorAllowed() {
      long parametersVa = this.va();
      return getMinimumVolumePercentErrorAllowed(parametersVa);
   }

   public int getResolution() {
      long parametersVa = this.va();
      return getResolution(parametersVa);
   }

   public boolean getShrinkWrap() {
      long parametersVa = this.va();
      return getShrinkWrap(parametersVa);
   }

   public boolean isDebugOutputEnabled() {
      return this.enableDebugOutput;
   }

   public Parameters setAsyncAcd(boolean setting) {
      long parametersVa = this.va();
      setAsyncAcd(parametersVa, setting);
      return this;
   }

   public Parameters setDebugOutputEnabled(boolean setting) {
      this.enableDebugOutput = setting;
      return this;
   }

   public Parameters setFillMode(FillMode mode) {
      long parametersVa = this.va();
      int ordinal = mode.ordinal();
      setFillMode(parametersVa, ordinal);
      return this;
   }

   public Parameters setFindBestPlane(boolean setting) {
      long parameterVa = this.va();
      setFindBestPlane(parameterVa, setting);
      return this;
   }

   public Parameters setMaxConvexHulls(int number) {
      assert number >= 1 && number <= 1024 : "number = " + number;

      long parameterVa = this.va();
      setMaxConvexHulls(parameterVa, number);
      return this;
   }

   public Parameters setMaxNumVerticesPerCh(int number) {
      assert number >= 4 && number <= 2048 : "number = " + number;

      long parameterVa = this.va();
      setMaxNumVerticesPerCh(parameterVa, number);
      return this;
   }

   public Parameters setMaxRecursionDepth(int depth) {
      assert depth >= 2 && depth <= 64 : "depth = " + depth;

      long parameterVa = this.va();
      setMaxRecursionDepth(parameterVa, depth);
      return this;
   }

   public Parameters setMinEdgeLength(int length) {
      assert length >= 1 && length <= 32 : "length = " + length;

      long parametersVa = this.va();
      setMinEdgeLength(parametersVa, length);
      return this;
   }

   public Parameters setMinimumVolumePercentErrorAllowed(double percentage) {
      assert percentage >= 0.0 && percentage <= 100.0 : "percentage" + percentage;

      long parameterVa = this.va();
      setMinimumVolumePercentErrorAllowed(parameterVa, percentage);
      return this;
   }

   public Parameters setResolution(int maxVoxels) {
      assert maxVoxels >= 10000 && maxVoxels <= 64000000 : "maxVoxels = " + maxVoxels;

      long parametersVa = this.va();
      setResolution(parametersVa, maxVoxels);
      return this;
   }

   public Parameters setShrinkWrap(boolean setting) {
      long parameterVa = this.va();
      setShrinkWrap(parameterVa, setting);
      return this;
   }

   @Override
   public boolean equals(Object otherObject) {
      boolean result;
      if (otherObject == this) {
         result = true;
      } else if (otherObject != null && otherObject.getClass() == this.getClass()) {
         Parameters other = (Parameters)otherObject;
         result = this.getAsyncAcd() == other.getAsyncAcd()
            && this.getFillMode() == other.getFillMode()
            && this.getFindBestPlane() == other.getFindBestPlane()
            && this.getMaxConvexHulls() == other.getMaxConvexHulls()
            && this.getMaxNumVerticesPerCh() == other.getMaxNumVerticesPerCh()
            && this.getMaxRecursionDepth() == other.getMaxRecursionDepth()
            && this.getMinEdgeLength() == other.getMinEdgeLength()
            && this.getMinimumVolumePercentErrorAllowed() == other.getMinimumVolumePercentErrorAllowed()
            && this.getResolution() == other.getResolution()
            && this.getShrinkWrap() == other.getShrinkWrap()
            && this.isDebugOutputEnabled() == other.isDebugOutputEnabled();
      } else {
         result = false;
      }

      return result;
   }

   @Override
   public int hashCode() {
      return Objects.hash(
         this.getAsyncAcd(),
         this.getFillMode(),
         this.getFindBestPlane(),
         this.getMaxConvexHulls(),
         this.getMaxNumVerticesPerCh(),
         this.getMaxRecursionDepth(),
         this.getMinEdgeLength(),
         this.getMinimumVolumePercentErrorAllowed(),
         this.getResolution(),
         this.getShrinkWrap(),
         this.isDebugOutputEnabled()
      );
   }

   @Override
   public String toString() {
      return String.format(
         "Parameters[%n async=%s  debug=%s  %s  findBest=%s%n maxHulls=%s  maxRecursion=%s  maxVerticesPH=%s  minEdge=%s%n resolution=%s  shrink=%s  volumeErr=%s%%%n]",
         this.getAsyncAcd(),
         this.isDebugOutputEnabled(),
         this.getFillMode(),
         this.getFindBestPlane(),
         this.getMaxConvexHulls(),
         this.getMaxRecursionDepth(),
         this.getMaxNumVerticesPerCh(),
         this.getMinEdgeLength(),
         this.getResolution(),
         this.getShrinkWrap(),
         this.getMinimumVolumePercentErrorAllowed()
      );
   }

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native boolean getAsyncAcd(long var0);

   private static native int getFillMode(long var0);

   private static native boolean getFindBestPlane(long var0);

   private static native int getMaxConvexHulls(long var0);

   private static native int getMaxNumVerticesPerCh(long var0);

   private static native int getMaxRecursionDepth(long var0);

   private static native int getMinEdgeLength(long var0);

   private static native double getMinimumVolumePercentErrorAllowed(long var0);

   private static native int getResolution(long var0);

   private static native boolean getShrinkWrap(long var0);

   private static native void setAsyncAcd(long var0, boolean var2);

   private static native void setFillMode(long var0, int var2);

   private static native void setFindBestPlane(long var0, boolean var2);

   private static native void setMaxConvexHulls(long var0, int var2);

   private static native void setMaxNumVerticesPerCh(long var0, int var2);

   private static native void setMaxRecursionDepth(long var0, int var2);

   private static native void setMinEdgeLength(long var0, int var2);

   private static native void setMinimumVolumePercentErrorAllowed(long var0, double var2);

   private static native void setResolution(long var0, int var2);

   private static native void setShrinkWrap(long var0, boolean var2);
}
