package ivf.shaded.stephengold.joltjni;

public final class CharacterContactSettings extends JoltPhysicsObject {
   public CharacterContactSettings(long settingsVa) {
      this.setVirtualAddress(settingsVa);
   }

   public boolean getCanPushCharacter() {
      long settingsVa = this.va();
      return getCanPushCharacter(settingsVa);
   }

   public boolean getCanReceiveImpulses() {
      long settingsVa = this.va();
      return getCanReceiveImpulses(settingsVa);
   }

   public void setCanPushCharacter(boolean setting) {
      long settingsVa = this.va();
      setCanPushCharacter(settingsVa, setting);
   }

   public void setCanReceiveImpulses(boolean setting) {
      long settingsVa = this.va();
      setCanReceiveImpulses(settingsVa, setting);
   }

   private static native boolean getCanPushCharacter(long var0);

   private static native boolean getCanReceiveImpulses(long var0);

   private static native void setCanPushCharacter(long var0, boolean var2);

   private static native void setCanReceiveImpulses(long var0, boolean var2);
}
