package ivf.shaded.stephengold.joltjni.std;

import ivf.shaded.stephengold.joltjni.JoltPhysicsObject;

public class UniformIntDistribution extends JoltPhysicsObject {
   public UniformIntDistribution(int min, int max) {
      long distributionVa = createDistribution(min, max);
      this.setVirtualAddress(distributionVa, () -> free(distributionVa));
   }

   public int nextInt(RandomNumberEngine generator) {
      long distributionVa = this.va();
      long generatorVa = generator.targetVa();
      int result;
      if (generator instanceof DefaultRandomEngine) {
         result = nextIntDre(distributionVa, generatorVa);
      } else {
         if (!(generator instanceof Mt19937)) {
            String className = generator.getClass().getSimpleName();
            throw new IllegalArgumentException("className = " + className);
         }

         result = nextIntMt(distributionVa, generatorVa);
      }

      return result;
   }

   private static native long createDistribution(int var0, int var1);

   private static native void free(long var0);

   private static native int nextIntDre(long var0, long var2);

   private static native int nextIntMt(long var0, long var2);
}
