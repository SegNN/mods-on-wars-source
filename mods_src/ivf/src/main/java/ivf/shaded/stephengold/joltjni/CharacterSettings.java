package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstCharacterSettings;
import ivf.shaded.stephengold.joltjni.template.RefTarget;

public class CharacterSettings extends CharacterBaseSettings implements ConstCharacterSettings, RefTarget {
   public CharacterSettings() {
      long settingsVa = createDefault();
      long refVa = toRef(settingsVa);
      Runnable freeingAction = () -> CharacterSettingsRef.free(refVa);
      this.setVirtualAddress(settingsVa, freeingAction);
   }

   public CharacterSettings(ConstCharacterSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      long refVa = toRef(copyVa);
      Runnable freeingAction = () -> CharacterSettingsRef.free(refVa);
      this.setVirtualAddress(copyVa, freeingAction);
   }

   CharacterSettings(long settingsVa) {
      long refVa = toRef(settingsVa);
      Runnable freeingAction = () -> CharacterSettingsRef.free(refVa);
      this.setVirtualAddress(settingsVa, freeingAction);
   }

   public void set(ConstCharacterSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setFriction(float friction) {
      long settingsVa = this.va();
      setFriction(settingsVa, friction);
   }

   public void setGravityFactor(float factor) {
      long settingsVa = this.va();
      setGravityFactor(settingsVa, factor);
   }

   public void setLayer(int objLayer) {
      long settingsVa = this.va();
      setLayer(settingsVa, objLayer);
   }

   public void setMass(float mass) {
      long settingsVa = this.va();
      setMass(settingsVa, mass);
   }

   @Override
   public float getFriction() {
      long settingsVa = this.va();
      return getFriction(settingsVa);
   }

   @Override
   public float getGravityFactor() {
      long settingsVa = this.va();
      return getGravityFactor(settingsVa);
   }

   @Override
   public int getLayer() {
      long settingsVa = this.va();
      return getLayer(settingsVa);
   }

   @Override
   public float getMass() {
      long settingsVa = this.va();
      return getMass(settingsVa);
   }

   @Override
   public void setEmbedded() {
      long settingsVa = this.va();
      setEmbedded(settingsVa);
   }

   public CharacterSettingsRef toRef() {
      long settingsVa = this.va();
      long refVa = toRef(settingsVa);
      return new CharacterSettingsRef(refVa, this);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   static native float getFriction(long var0);

   static native float getGravityFactor(long var0);

   static native int getLayer(long var0);

   static native float getMass(long var0);

   private static native void setEmbedded(long var0);

   static native void setFriction(long var0, float var2);

   static native void setGravityFactor(long var0, float var2);

   static native void setLayer(long var0, int var2);

   static native void setMass(long var0, float var2);

   private static native long toRef(long var0);
}
