package ivf.shaded.stephengold.joltjni;

public abstract class JobSystem extends NonCopyable {
   JobSystem() {
   }

   public int getMaxConcurrency() {
      long systemVa = this.va();
      return getMaxConcurrency(systemVa);
   }

   private static native int getMaxConcurrency(long var0);
}
