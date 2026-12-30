package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstContactSettings;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;

public class ContactSettings extends JoltPhysicsObject implements ConstContactSettings {
   public ContactSettings() {
      long settingsVa = createContactSettings();
      this.setVirtualAddress(settingsVa, () -> free(settingsVa));
   }

   public ContactSettings(long settingsVa) {
      this.setVirtualAddress(settingsVa);
   }

   public void setCombinedFriction(float friction) {
      long settingsVa = this.va();
      setCombinedFriction(settingsVa, friction);
   }

   public void setCombinedRestitution(float restitution) {
      long settingsVa = this.va();
      setCombinedRestitution(settingsVa, restitution);
   }

   public void setInvInertiaScale1(float factor) {
      long settingsVa = this.va();
      setInvInertiaScale1(settingsVa, factor);
   }

   public void setInvInertiaScale2(float factor) {
      long settingsVa = this.va();
      setInvInertiaScale2(settingsVa, factor);
   }

   public void setInvMassScale1(float factor) {
      long settingsVa = this.va();
      setInvMassScale1(settingsVa, factor);
   }

   public void setInvMassScale2(float factor) {
      long settingsVa = this.va();
      setInvMassScale2(settingsVa, factor);
   }

   public void setIsSensor(boolean setting) {
      long settingsVa = this.va();
      setIsSensor(settingsVa, setting);
   }

   public void setRelativeAngularSurfaceVelocity(Vec3Arg omega) {
      long settingsVa = this.va();
      float wx = omega.getX();
      float wy = omega.getY();
      float wz = omega.getZ();
      setRelativeAngularSurfaceVelocity(settingsVa, wx, wy, wz);
   }

   public void setRelativeLinearSurfaceVelocity(Vec3Arg velocity) {
      long settingsVa = this.va();
      float vx = velocity.getX();
      float vy = velocity.getY();
      float vz = velocity.getZ();
      setRelativeLinearSurfaceVelocity(settingsVa, vx, vy, vz);
   }

   @Override
   public float getCombinedFriction() {
      long settingsVa = this.va();
      return getCombinedFriction(settingsVa);
   }

   @Override
   public float getCombinedRestitution() {
      long settingsVa = this.va();
      return getCombinedRestitution(settingsVa);
   }

   @Override
   public float getInvInertiaScale1() {
      long settingsVa = this.va();
      return getInvInertiaScale1(settingsVa);
   }

   @Override
   public float getInvInertiaScale2() {
      long settingsVa = this.va();
      return getInvInertiaScale2(settingsVa);
   }

   @Override
   public float getInvMassScale1() {
      long settingsVa = this.va();
      return getInvMassScale1(settingsVa);
   }

   @Override
   public float getInvMassScale2() {
      long settingsVa = this.va();
      return getInvMassScale2(settingsVa);
   }

   @Override
   public boolean getIsSensor() {
      long settingsVa = this.va();
      return getIsSensor(settingsVa);
   }

   @Override
   public Vec3 getRelativeAngularSurfaceVelocity() {
      long settingsVa = this.va();
      float wx = getRelativeAngularSurfaceVelocityX(settingsVa);
      float wy = getRelativeAngularSurfaceVelocityY(settingsVa);
      float wz = getRelativeAngularSurfaceVelocityZ(settingsVa);
      return new Vec3(wx, wy, wz);
   }

   @Override
   public Vec3 getRelativeLinearSurfaceVelocity() {
      long settingsVa = this.va();
      float vx = getRelativeLinearSurfaceVelocityX(settingsVa);
      float vy = getRelativeLinearSurfaceVelocityY(settingsVa);
      float vz = getRelativeLinearSurfaceVelocityZ(settingsVa);
      return new Vec3(vx, vy, vz);
   }

   private static native long createContactSettings();

   private static native void free(long var0);

   private static native float getCombinedFriction(long var0);

   private static native float getCombinedRestitution(long var0);

   private static native float getInvInertiaScale1(long var0);

   private static native float getInvInertiaScale2(long var0);

   private static native float getInvMassScale1(long var0);

   private static native float getInvMassScale2(long var0);

   private static native boolean getIsSensor(long var0);

   private static native float getRelativeAngularSurfaceVelocityX(long var0);

   private static native float getRelativeAngularSurfaceVelocityY(long var0);

   private static native float getRelativeAngularSurfaceVelocityZ(long var0);

   private static native float getRelativeLinearSurfaceVelocityX(long var0);

   private static native float getRelativeLinearSurfaceVelocityY(long var0);

   private static native float getRelativeLinearSurfaceVelocityZ(long var0);

   private static native void setCombinedFriction(long var0, float var2);

   private static native void setCombinedRestitution(long var0, float var2);

   private static native void setInvInertiaScale1(long var0, float var2);

   private static native void setInvInertiaScale2(long var0, float var2);

   private static native void setInvMassScale1(long var0, float var2);

   private static native void setInvMassScale2(long var0, float var2);

   private static native void setIsSensor(long var0, boolean var2);

   private static native void setRelativeAngularSurfaceVelocity(long var0, float var2, float var3, float var4);

   private static native void setRelativeLinearSurfaceVelocity(long var0, float var2, float var3, float var4);
}
