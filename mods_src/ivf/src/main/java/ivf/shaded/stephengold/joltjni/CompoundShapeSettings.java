package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import ivf.shaded.stephengold.joltjni.readonly.ConstShapeSettings;
import ivf.shaded.stephengold.joltjni.readonly.QuatArg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.vhacd.ConvexHull;
import java.nio.FloatBuffer;
import java.util.Collection;

public abstract class CompoundShapeSettings extends ShapeSettings {
   CompoundShapeSettings() {
   }

   public CompoundShapeSettings addHulls(Collection<ConvexHull> hulls) {
      for (ConvexHull hull : hulls) {
         FloatBuffer points = hull.getPointsAsBuffer();
         int numFloats = points.capacity();
         int numPoints = numFloats / 3;
         ConvexHullShapeSettings childSettings = new ConvexHullShapeSettings(numPoints, points);
         this.addShape(0.0F, 0.0F, 0.0F, childSettings);
         childSettings.close();
      }

      return this;
   }

   public CompoundShapeSettings addShape(float xOffset, float yOffset, float zOffset, ConstShape subShape) {
      long settingsVa = this.va();
      float rotW = 1.0F;
      float rotX = 0.0F;
      float rotY = 0.0F;
      float rotZ = 0.0F;
      long subShapeVa = subShape.targetVa();
      addShape(settingsVa, xOffset, yOffset, zOffset, rotX, rotY, rotZ, rotW, subShapeVa);
      return this;
   }

   public CompoundShapeSettings addShape(float xOffset, float yOffset, float zOffset, ConstShapeSettings subSettings) {
      long settingsVa = this.va();
      float rotW = 1.0F;
      float rotX = 0.0F;
      float rotY = 0.0F;
      float rotZ = 0.0F;
      long subSettingsVa = subSettings.targetVa();
      addShapeSettings(settingsVa, xOffset, yOffset, zOffset, rotX, rotY, rotZ, rotW, subSettingsVa);
      return this;
   }

   public CompoundShapeSettings addShape(Vec3Arg offset, QuatArg rotation, ConstShape subShape) {
      long settingsVa = this.va();
      float offsetX = offset.getX();
      float offsetY = offset.getY();
      float offsetZ = offset.getZ();
      float rotW = rotation.getW();
      float rotX = rotation.getX();
      float rotY = rotation.getY();
      float rotZ = rotation.getZ();
      long subShapeVa = subShape.targetVa();
      addShape(settingsVa, offsetX, offsetY, offsetZ, rotX, rotY, rotZ, rotW, subShapeVa);
      return this;
   }

   public CompoundShapeSettings addShape(Vec3Arg offset, QuatArg rotation, ConstShapeSettings subSettings) {
      long settingsVa = this.va();
      float offsetX = offset.getX();
      float offsetY = offset.getY();
      float offsetZ = offset.getZ();
      float rotW = rotation.getW();
      float rotX = rotation.getX();
      float rotY = rotation.getY();
      float rotZ = rotation.getZ();
      long subSettingsVa = subSettings.targetVa();
      addShapeSettings(settingsVa, offsetX, offsetY, offsetZ, rotX, rotY, rotZ, rotW, subSettingsVa);
      return this;
   }

   private static native void addShape(long var0, float var2, float var3, float var4, float var5, float var6, float var7, float var8, long var9);

   private static native void addShapeSettings(long var0, float var2, float var3, float var4, float var5, float var6, float var7, float var8, long var9);
}
