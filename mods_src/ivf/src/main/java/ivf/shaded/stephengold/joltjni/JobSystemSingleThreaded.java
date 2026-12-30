package ivf.shaded.stephengold.joltjni;

public class JobSystemSingleThreaded extends JobSystem {
   public JobSystemSingleThreaded(int maxJobs) {
      assert maxJobs > 1 && (maxJobs & maxJobs - 1) == 0 : "maxJobs = " + maxJobs;

      long systemVa = createJobSystem(maxJobs);
      this.setVirtualAddress(systemVa, () -> free(systemVa));
   }

   private static native long createJobSystem(int var0);

   private static native void free(long var0);
}
