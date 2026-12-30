package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EBackFaceMode;
import ivf.shaded.stephengold.joltjni.readonly.ConstShapeCastSettings;

public class ShapeCastSettings extends CollideSettingsBase implements ConstShapeCastSettings {
   public ShapeCastSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsOwner(settingsVa);
   }

   public ShapeCastSettings(ConstShapeCastSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsOwner(copyVa);
   }

   public void set(ConstShapeCastSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setBackFaceModeConvex(EBackFaceMode mode) {
      long settingsVa = this.va();
      int ordinal = mode.ordinal();
      setBackFaceModeConvex(settingsVa, ordinal);
   }

   public void setBackFaceModeTriangles(EBackFaceMode mode) {
      long settingsVa = this.va();
      int ordinal = mode.ordinal();
      setBackFaceModeTriangles(settingsVa, ordinal);
   }

   public void setExtraConvexRadius(float margin) {
      long settingsVa = this.va();
      setExtraConvexRadius(settingsVa, margin);
   }

   public void setReturnDeepestPoint(boolean enable) {
      long settingsVa = this.va();
      setReturnDeepestPoint(settingsVa, enable);
   }

   public void setUseShrunkenShapeAndConvexRadius(boolean enable) {
      long settingsVa = this.va();
      setUseShrunkenShapeAndConvexRadius(settingsVa, enable);
   }

   @Override
   public EBackFaceMode getBackFaceModeConvex() {
      long settingsVa = this.va();
      int ordinal = getBackFaceModeConvex(settingsVa);
      return EBackFaceMode.values()[ordinal];
   }

   @Override
   public EBackFaceMode getBackFaceModeTriangles() {
      long settingsVa = this.va();
      int ordinal = getBackFaceModeTriangles(settingsVa);
      return EBackFaceMode.values()[ordinal];
   }

   @Override
   public float getExtraConvexRadius() {
      long settingsVa = this.va();
      return getExtraConvexRadius(settingsVa);
   }

   @Override
   public boolean getReturnDeepestPoint() {
      long settingsVa = this.va();
      return getReturnDeepestPoint(settingsVa);
   }

   @Override
   public boolean getUseShrunkenShapeAndConvexRadius() {
      long settingsVa = this.va();
      return getUseShrunkenShapeAndConvexRadius(settingsVa);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native int getBackFaceModeConvex(long var0);

   private static native int getBackFaceModeTriangles(long var0);

   private static native float getExtraConvexRadius(long var0);

   private static native boolean getReturnDeepestPoint(long var0);

   private static native boolean getUseShrunkenShapeAndConvexRadius(long var0);

   private static native void setBackFaceModeConvex(long var0, int var2);

   private static native void setBackFaceModeTriangles(long var0, int var2);

   private static native void setExtraConvexRadius(long var0, float var2);

   private static native void setReturnDeepestPoint(long var0, boolean var2);

   private static native void setUseShrunkenShapeAndConvexRadius(long var0, boolean var2);
}
