package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EActiveEdgeMode;
import ivf.shaded.stephengold.joltjni.enumerate.ECollectFacesMode;
import ivf.shaded.stephengold.joltjni.readonly.ConstCollideSettingsBase;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;

public class CollideSettingsBase extends JoltPhysicsObject implements ConstCollideSettingsBase {
   CollideSettingsBase() {
   }

   public void setActiveEdgeMode(EActiveEdgeMode mode) {
      long settingsVa = this.va();
      int ordinal = mode.ordinal();
      setActiveEdgeMode(settingsVa, ordinal);
   }

   public void setActiveEdgeMovementDirection(Vec3Arg direction) {
      long settingsVa = this.va();
      float dx = direction.getX();
      float dy = direction.getY();
      float dz = direction.getZ();
      setActiveEdgeMovementDirection(settingsVa, dx, dy, dz);
   }

   public void setCollectFacesMode(ECollectFacesMode mode) {
      long settingsVa = this.va();
      int ordinal = mode.ordinal();
      setCollectFacesMode(settingsVa, ordinal);
   }

   public void setCollisionTolerance(float tolerance) {
      long settingsVa = this.va();
      setCollisionTolerance(settingsVa, tolerance);
   }

   public void setPenetrationTolerance(float tolerance) {
      long settingsVa = this.va();
      setPenetrationTolerance(settingsVa, tolerance);
   }

   final void setVirtualAddressAsOwner(long settingsVa) {
      Runnable freeingAction = () -> free(settingsVa);
      this.setVirtualAddress(settingsVa, freeingAction);
   }

   @Override
   public EActiveEdgeMode getActiveEdgeMode() {
      long settingsVa = this.va();
      int ordinal = getActiveEdgeMode(settingsVa);
      return EActiveEdgeMode.values()[ordinal];
   }

   @Override
   public Vec3 getActiveEdgeMovementDirection() {
      long settingsVa = this.va();
      float dx = getActiveEdgeMovementDirectionX(settingsVa);
      float dy = getActiveEdgeMovementDirectionY(settingsVa);
      float dz = getActiveEdgeMovementDirectionZ(settingsVa);
      return new Vec3(dx, dy, dz);
   }

   @Override
   public ECollectFacesMode getCollectFacesMode() {
      long settingsVa = this.va();
      int ordinal = getCollectFacesMode(settingsVa);
      return ECollectFacesMode.values()[ordinal];
   }

   @Override
   public float getCollisionTolerance() {
      long settingsVa = this.va();
      return getCollisionTolerance(settingsVa);
   }

   @Override
   public float getPenetrationTolerance() {
      long settingsVa = this.va();
      return getPenetrationTolerance(settingsVa);
   }

   private static native void free(long var0);

   private static native int getActiveEdgeMode(long var0);

   private static native float getActiveEdgeMovementDirectionX(long var0);

   private static native float getActiveEdgeMovementDirectionY(long var0);

   private static native float getActiveEdgeMovementDirectionZ(long var0);

   private static native int getCollectFacesMode(long var0);

   private static native float getCollisionTolerance(long var0);

   private static native float getPenetrationTolerance(long var0);

   private static native void setActiveEdgeMode(long var0, int var2);

   private static native void setActiveEdgeMovementDirection(long var0, float var2, float var3, float var4);

   private static native void setCollectFacesMode(long var0, int var2);

   private static native void setCollisionTolerance(long var0, float var2);

   private static native void setPenetrationTolerance(long var0, float var2);
}
