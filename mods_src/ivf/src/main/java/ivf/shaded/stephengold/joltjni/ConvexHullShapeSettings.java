package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EShapeSubType;
import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsMaterial;
import ivf.shaded.stephengold.joltjni.readonly.Mat44Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;
import java.util.Collection;

public class ConvexHullShapeSettings extends ConvexShapeSettings {
   private static final int numAxes = 3;

   public ConvexHullShapeSettings(Collection<?> points) {
      this(points, 0.05F);
   }

   public ConvexHullShapeSettings(Collection<?> points, float maxConvexRadius) {
      this(points, maxConvexRadius, null);
   }

   public ConvexHullShapeSettings(Collection<?> points, float maxConvexRadius, ConstPhysicsMaterial material) {
      int numPoints = points.size();
      long settingsVa;
      if (numPoints == 0) {
         settingsVa = createDefault();
      } else {
         int numFloats = 3 * numPoints;
         FloatBuffer buffer = Jolt.newDirectFloatBuffer(numFloats);

         for (Object element : points) {
            Vec3Arg point = (Vec3Arg)element;
            point.put(buffer);
         }

         long materialVa = material == null ? 0L : material.targetVaOrZero();
         settingsVa = createSettings(numPoints, buffer, maxConvexRadius, materialVa);
      }

      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.ConvexHull);
   }

   public ConvexHullShapeSettings(ConvexHullShapeSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsCoOwner(copyVa, EShapeSubType.ConvexHull);
   }

   public ConvexHullShapeSettings(int numPoints, FloatBuffer points) {
      this(numPoints, points, 0.05F);
   }

   public ConvexHullShapeSettings(int numPoints, FloatBuffer points, float maxConvexRadius) {
      this(numPoints, points, maxConvexRadius, null);
   }

   public ConvexHullShapeSettings(int numPoints, FloatBuffer points, float maxConvexRadius, ConstPhysicsMaterial material) {
      assert points.isDirect();

      long materialVa = material == null ? 0L : material.targetVaOrZero();
      long settingsVa = createSettings(numPoints, points, maxConvexRadius, materialVa);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.ConvexHull);
   }

   ConvexHullShapeSettings(long settingsVa) {
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.ConvexHull);
   }

   public ConvexHullShapeSettings(Vec3Arg... points) {
      int numPoints = points.length;
      long settingsVa;
      if (points.length == 0) {
         settingsVa = createDefault();
      } else {
         int numFloats = 3 * numPoints;
         FloatBuffer buffer = Jolt.newDirectFloatBuffer(numFloats);

         for (Vec3Arg point : points) {
            point.put(buffer);
         }

         settingsVa = createSettings(numPoints, buffer, 0.05F, 0L);
      }

      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.ConvexHull);
   }

   public ConvexHullShapeSettings(Vec3Arg[] points, float maxConvexRadius) {
      this(points, maxConvexRadius, null);
   }

   public ConvexHullShapeSettings(Vec3Arg[] points, float maxConvexRadius, ConstPhysicsMaterial material) {
      int numPoints = points.length;
      int numFloats = 3 * numPoints;
      FloatBuffer buffer = Jolt.newDirectFloatBuffer(numFloats);

      for (Vec3Arg point : points) {
         point.put(buffer);
      }

      long materialVa = material == null ? 0L : material.targetVaOrZero();
      long settingsVa = createSettings(numPoints, buffer, maxConvexRadius, materialVa);
      this.setVirtualAddressAsCoOwner(settingsVa, EShapeSubType.ConvexHull);
   }

   public ConvexHullShapeSettings addPoint(Vec3Arg point) {
      long settingsVa = this.va();
      float x = point.getX();
      float y = point.getY();
      float z = point.getZ();
      addPoint(settingsVa, x, y, z);
      return this;
   }

   public Vec3 copyPoint(int index) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPoint(settingsVa, index, storeFloats);
      return new Vec3(storeFloats);
   }

   public Vec3[] copyPoints() {
      long settingsVa = this.va();
      int numPoints = countPoints(settingsVa);
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      Vec3[] result = new Vec3[numPoints];

      for (int i = 0; i < numPoints; i++) {
         getPoint(settingsVa, i, storeFloats);
         result[i] = new Vec3(storeFloats);
      }

      return result;
   }

   public int countPoints() {
      long settingsVa = this.va();
      return countPoints(settingsVa);
   }

   public float getHullTolerance() {
      long settingsVa = this.va();
      return getHullTolerance(settingsVa);
   }

   public float getMaxConvexRadius() {
      long settingsVa = this.va();
      return getMaxConvexRadius(settingsVa);
   }

   public float getMaxErrorConvexRadius() {
      long settingsVa = this.va();
      return getMaxErrorConvexRadius(settingsVa);
   }

   public void set(ConvexHullShapeSettings source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   public ConvexHullShapeSettings setHullTolerance(float tolerance) {
      long settingsVa = this.va();
      setHullTolerance(settingsVa, tolerance);
      return this;
   }

   public ConvexHullShapeSettings setMaxConvexRadius(float radius) {
      long settingsVa = this.va();
      setMaxConvexRadius(settingsVa, radius);
      return this;
   }

   public ConvexHullShapeSettings setMaxErrorConvexRadius(float maxError) {
      long settingsVa = this.va();
      setMaxErrorConvexRadius(settingsVa, maxError);
      return this;
   }

   public ConvexHullShapeSettings setPoint(int index, Vec3Arg point) {
      long settingsVa = this.va();
      float x = point.getX();
      float y = point.getY();
      float z = point.getZ();
      setPoint(settingsVa, index, x, y, z);
      return this;
   }

   public ConvexHullShapeSettings setPoints(Vec3Arg... points) {
      int numPoints = points.length;
      int numFloats = 3 * numPoints;
      FloatBuffer buffer = Jolt.newDirectFloatBuffer(numFloats);

      for (Vec3Arg point : points) {
         point.put(buffer);
      }

      long settingsVa = this.va();
      setPoints(settingsVa, numPoints, buffer);
      return this;
   }

   public ConvexHullShapeSettings transformPoints(Mat44Arg matrix) {
      long settingsVa = this.va();
      long matrixVa = matrix.targetVa();
      transformPoints(settingsVa, matrixVa);
      return this;
   }

   private static native void addPoint(long var0, float var2, float var3, float var4);

   private static native void assign(long var0, long var2);

   private static native int countPoints(long var0);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native long createSettings(int var0, FloatBuffer var1, float var2, long var3);

   private static native float getHullTolerance(long var0);

   private static native float getMaxConvexRadius(long var0);

   private static native float getMaxErrorConvexRadius(long var0);

   private static native void getPoint(long var0, int var2, FloatBuffer var3);

   private static native void setHullTolerance(long var0, float var2);

   private static native void setMaxConvexRadius(long var0, float var2);

   private static native void setMaxErrorConvexRadius(long var0, float var2);

   private static native void setPoint(long var0, int var2, float var3, float var4, float var5);

   private static native void setPoints(long var0, int var2, FloatBuffer var3);

   private static native void transformPoints(long var0, long var2);
}
