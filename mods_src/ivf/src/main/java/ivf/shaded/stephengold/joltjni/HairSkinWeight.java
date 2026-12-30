package ivf.shaded.stephengold.joltjni;

public class HairSkinWeight extends JoltPhysicsObject {
   public HairSkinWeight() {
      long weightVa = createDefault();
      this.setVirtualAddress(weightVa, () -> free(weightVa));
   }

   public HairSkinWeight(HairSkinWeight original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public void set(HairSkinWeight source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);
}
