package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstWheelSettingsTv;

public class WheelSettingsTv extends WheelSettings implements ConstWheelSettingsTv {
   public WheelSettingsTv() {
      long settingsVa = createDefault();
      long refVa = toRef(settingsVa);
      Runnable freeingAction = () -> WheelSettingsTvRef.free(refVa);
      this.setVirtualAddress(settingsVa, freeingAction);
   }

   public WheelSettingsTv(ConstWheelSettingsTv original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      long refVa = toRef(copyVa);
      Runnable freeingAction = () -> WheelSettingsTvRef.free(refVa);
      this.setVirtualAddress(copyVa, freeingAction);
   }

   WheelSettingsTv(long settingsVa) {
      long refVa = toRef(settingsVa);
      Runnable freeingAction = () -> WheelSettingsTvRef.free(refVa);
      this.setVirtualAddress(settingsVa, freeingAction);
   }

   public void set(ConstWheelSettingsTv source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setLateralFriction(float friction) {
      long settingsVa = this.va();
      setLateralFriction(settingsVa, friction);
   }

   public void setLongitudinalFriction(float friction) {
      long settingsVa = this.va();
      setLongitudinalFriction(settingsVa, friction);
   }

   @Override
   public float getLateralFriction() {
      long settingsVa = this.va();
      return getLateralFriction(settingsVa);
   }

   @Override
   public float getLongitudinalFriction() {
      long settingsVa = this.va();
      return getLongitudinalFriction(settingsVa);
   }

   @Override
   public int getRefCount() {
      long settingsVa = this.va();
      return getRefCount(settingsVa);
   }

   @Override
   public void setEmbedded() {
      long settingsVa = this.va();
      setEmbedded(settingsVa);
   }

   public WheelSettingsTvRef toRef() {
      long settingsVa = this.va();
      long refVa = toRef(settingsVa);
      return new WheelSettingsTvRef(refVa, this);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   static native float getLateralFriction(long var0);

   static native float getLongitudinalFriction(long var0);

   private static native int getRefCount(long var0);

   private static native void setEmbedded(long var0);

   static native void setLateralFriction(long var0, float var2);

   static native void setLongitudinalFriction(long var0, float var2);

   private static native long toRef(long var0);
}
