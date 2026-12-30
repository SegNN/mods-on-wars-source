package ivf.shaded.stephengold.joltjni;

public class Skinned extends JoltPhysicsObject {
   public Skinned() {
      long skinnedVa = createDefault();
      this.setVirtualAddress(skinnedVa, () -> free(skinnedVa));
   }

   public Skinned(int vertexIndex, float maxDistance, float backstopDistance, float backstopRadius) {
      long skinnedVa = createBackstopped(vertexIndex, maxDistance, backstopDistance, backstopRadius);
      this.setVirtualAddress(skinnedVa, () -> free(skinnedVa));
   }

   public Skinned(Skinned original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public SkinWeight getWeight(int index) {
      if (index >= 0 && index < 4) {
         long skinnedVa = this.va();
         long weightVa = getWeight(skinnedVa, index);
         return new SkinWeight(this, weightVa);
      } else {
         throw new IllegalArgumentException("index must be 0, 1, 2, or 3");
      }
   }

   public void normalizeWeights() {
      long skinnedVa = this.va();
      normalizeWeights(skinnedVa);
   }

   public void setWeight(int index, SkinWeight weight) {
      if (index >= 0 && index < 4) {
         long skinnedVa = this.va();
         long weightVa = weight.va();
         setWeight(skinnedVa, index, weightVa);
      } else {
         throw new IllegalArgumentException("index must be 0, 1, 2, or 3");
      }
   }

   private static native long createBackstopped(int var0, float var1, float var2, float var3);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native long getWeight(long var0, int var2);

   private static native void normalizeWeights(long var0);

   private static native void setWeight(long var0, int var2, long var3);
}
