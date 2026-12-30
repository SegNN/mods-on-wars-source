package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EBackFaceMode;
import ivf.shaded.stephengold.joltjni.readonly.ConstCollideShapeSettings;

public class CollideShapeSettings extends CollideSettingsBase implements ConstCollideShapeSettings {
   public CollideShapeSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddressAsOwner(settingsVa);
   }

   public CollideShapeSettings(ConstCollideShapeSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddressAsOwner(copyVa);
   }

   public void set(ConstCollideShapeSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setBackFaceMode(EBackFaceMode mode) {
      long settingsVa = this.va();
      int ordinal = mode.ordinal();
      setBackFaceMode(settingsVa, ordinal);
   }

   public void setInternalEdgeRemovalVertexToleranceSq(float toleranceSq) {
      long settingsVa = this.va();
      setInternalEdgeRemovalVertexToleranceSq(settingsVa, toleranceSq);
   }

   public void setMaxSeparationDistance(float distance) {
      long settingsVa = this.va();
      setMaxSeparationDistance(settingsVa, distance);
   }

   @Override
   public EBackFaceMode getBackFaceMode() {
      long settingsVa = this.va();
      int ordinal = getBackFaceMode(settingsVa);
      return EBackFaceMode.values()[ordinal];
   }

   @Override
   public float getInternalEdgeRemovalVertexToleranceSq() {
      long settingsVa = this.va();
      return getInternalEdgeRemovalVertexToleranceSq(settingsVa);
   }

   @Override
   public float getMaxSeparationDistance() {
      long settingsVa = this.va();
      return getMaxSeparationDistance(settingsVa);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native int getBackFaceMode(long var0);

   private static native float getInternalEdgeRemovalVertexToleranceSq(long var0);

   private static native float getMaxSeparationDistance(long var0);

   private static native void setBackFaceMode(long var0, int var2);

   private static native void setInternalEdgeRemovalVertexToleranceSq(long var0, float var2);

   private static native void setMaxSeparationDistance(long var0, float var2);
}
