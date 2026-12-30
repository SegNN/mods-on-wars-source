package ivf.shaded.stephengold.joltjni;

public class JobSystemThreadPool extends JobSystemWithBarrier {
   public JobSystemThreadPool(int maxJobs, int maxBarriers) {
      this(maxJobs, maxBarriers, -1);
   }

   public JobSystemThreadPool(int maxJobs, int maxBarriers, int numThreads) {
      assert maxJobs > 1 && (maxJobs & maxJobs - 1) == 0 : "maxJobs = " + maxJobs;

      long systemVa = createJobSystem(maxJobs, maxBarriers, numThreads);
      this.setVirtualAddress(systemVa, () -> free(systemVa));
   }

   public void setNumThreads(int numThreads) {
      long systemVa = this.va();
      setNumThreads(systemVa, numThreads);
   }

   private static native long createJobSystem(int var0, int var1, int var2);

   private static native void free(long var0);

   private static native void setNumThreads(long var0, int var2);
}
