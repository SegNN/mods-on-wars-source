package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstSoftBodyContactSettings;

public class SoftBodyContactSettings extends JoltPhysicsObject implements ConstSoftBodyContactSettings {
   public SoftBodyContactSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddress(settingsVa, () -> free(settingsVa));
   }

   public SoftBodyContactSettings(ConstSoftBodyContactSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public SoftBodyContactSettings(long settingsVa) {
      this.setVirtualAddress(settingsVa);
   }

   public void set(ConstSoftBodyContactSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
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

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native float getInvInertiaScale2(long var0);

   private static native float getInvMassScale1(long var0);

   private static native float getInvMassScale2(long var0);

   private static native boolean getIsSensor(long var0);

   private static native void setInvInertiaScale2(long var0, float var2);

   private static native void setInvMassScale1(long var0, float var2);

   private static native void setInvMassScale2(long var0, float var2);

   private static native void setIsSensor(long var0, boolean var2);
}
