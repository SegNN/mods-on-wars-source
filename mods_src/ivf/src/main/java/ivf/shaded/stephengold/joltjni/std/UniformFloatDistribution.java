package ivf.shaded.stephengold.joltjni.std;

import ivf.shaded.stephengold.joltjni.JoltPhysicsObject;

public class UniformFloatDistribution extends JoltPhysicsObject {
   public UniformFloatDistribution(float min, float max) {
      long distributionVa = createDistribution(min, max);
      this.setVirtualAddress(distributionVa, () -> free(distributionVa));
   }

   public float nextFloat(RandomNumberEngine generator) {
      long distributionVa = this.va();
      long generatorVa = generator.targetVa();
      float result;
      if (generator instanceof DefaultRandomEngine) {
         result = nextFloatDre(distributionVa, generatorVa);
      } else {
         if (!(generator instanceof Mt19937)) {
            String className = generator.getClass().getSimpleName();
            throw new IllegalArgumentException("className = " + className);
         }

         result = nextFloat(distributionVa, generatorVa);
      }

      return result;
   }

   private static native long createDistribution(float var0, float var1);

   private static native void free(long var0);

   private static native float nextFloat(long var0, long var2);

   private static native float nextFloatDre(long var0, long var2);
}
