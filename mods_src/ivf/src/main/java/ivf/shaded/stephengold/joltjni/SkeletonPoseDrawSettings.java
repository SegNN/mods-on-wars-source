package ivf.shaded.stephengold.joltjni;

public class SkeletonPoseDrawSettings extends JoltPhysicsObject {
   public SkeletonPoseDrawSettings() {
      assert Jolt.implementsDebugRendering();

      long settingsVa = createDrawSettings();
      this.setVirtualAddress(settingsVa, () -> free(settingsVa));
   }

   public SkeletonPoseDrawSettings(SkeletonPoseDrawSettings original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   private static native long createCopy(long var0);

   private static native long createDrawSettings();

   private static native void free(long var0);
}
