package ivf.shaded.stephengold.joltjni.std;

import ivf.shaded.stephengold.joltjni.JoltPhysicsObject;

public class DefaultRandomEngine extends JoltPhysicsObject implements RandomNumberEngine {
   public DefaultRandomEngine() {
      long generatorVa = createDefault();
      this.setVirtualAddress(generatorVa, () -> free(generatorVa));
   }

   public DefaultRandomEngine(int seed) {
      long generatorVa = createSeeded(seed);
      this.setVirtualAddress(generatorVa, () -> free(generatorVa));
   }

   @Override
   public long max() {
      long generatorVa = this.va();
      long result = max(generatorVa);

      assert result >= 0L : result;

      return result;
   }

   @Override
   public long min() {
      long generatorVa = this.va();
      long result = min(generatorVa);

      assert result >= 0L : result;

      return result;
   }

   @Override
   public int nextInt() {
      long generatorVa = this.va();
      return nextInt(generatorVa);
   }

   @Override
   public long nextUnsigned() {
      long generatorVa = this.va();
      long result = nextUnsigned(generatorVa);

      assert result >= 0L : result;

      return result;
   }

   @Override
   public void seed(int value) {
      long generatorVa = this.va();
      setSeed(generatorVa, value);
   }

   private static native long createDefault();

   private static native long createSeeded(int var0);

   private static native void free(long var0);

   private static native long max(long var0);

   private static native long min(long var0);

   private static native int nextInt(long var0);

   private static native long nextUnsigned(long var0);

   private static native void setSeed(long var0, int var2);
}
