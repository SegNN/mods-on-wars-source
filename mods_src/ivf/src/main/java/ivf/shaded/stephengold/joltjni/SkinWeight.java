package ivf.shaded.stephengold.joltjni;

public class SkinWeight extends JoltPhysicsObject {
   public SkinWeight() {
      long weightVa = createDefault();
      this.setVirtualAddress(weightVa, () -> free(weightVa));
   }

   public SkinWeight(int invBindIndex, float weight) {
      long weightVa = create(invBindIndex, weight);
      this.setVirtualAddress(weightVa, () -> free(weightVa));
   }

   SkinWeight(JoltPhysicsObject container, long weightVa) {
      super(container, weightVa);
   }

   public SkinWeight(SkinWeight original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public int getInvBindIndex() {
      long weightVa = this.va();
      return getInvBindIndex(weightVa);
   }

   public float getWeight() {
      long weightVa = this.va();
      return getWeight(weightVa);
   }

   public void set(SkinWeight source) {
      long targetVa = this.va();
      long sourceVa = source.va();
      assign(targetVa, sourceVa);
   }

   private static native void assign(long var0, long var2);

   private static native long create(int var0, float var1);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native int getInvBindIndex(long var0);

   private static native float getWeight(long var0);
}
