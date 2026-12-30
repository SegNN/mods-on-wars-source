package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EBackFaceMode;
import ivf.shaded.stephengold.joltjni.readonly.ConstRayCastSettings;

public class RayCastSettings extends JoltPhysicsObject implements ConstRayCastSettings {
   public RayCastSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddress(settingsVa, () -> free(settingsVa));
   }

   public RayCastSettings(ConstRayCastSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public void set(ConstRayCastSettings source) {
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

   public void setTreatConvexAsSolid(boolean setting) {
      long settingsVa = this.va();
      setTreatConvexAsSolid(settingsVa, setting);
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
   public boolean getTreatConvexAsSolid() {
      long settingsVa = this.va();
      return getTreatConvexAsSolid(settingsVa);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native int getBackFaceModeConvex(long var0);

   private static native int getBackFaceModeTriangles(long var0);

   private static native boolean getTreatConvexAsSolid(long var0);

   private static native void setBackFaceModeConvex(long var0, int var2);

   private static native void setBackFaceModeTriangles(long var0, int var2);

   private static native void setTreatConvexAsSolid(long var0, boolean var2);
}
