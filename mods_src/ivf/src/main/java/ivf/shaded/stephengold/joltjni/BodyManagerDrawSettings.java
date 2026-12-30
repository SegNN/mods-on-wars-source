package ivf.shaded.stephengold.joltjni;

public class BodyManagerDrawSettings extends JoltPhysicsObject {
   public BodyManagerDrawSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddress(settingsVa, () -> free(settingsVa));
   }

   public BodyManagerDrawSettings(BodyManagerDrawSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);
}
