package ivf.physics.backend;

public final class NativeDiagnostics {
   private NativeDiagnostics() {
   }

   public static boolean enabled() {
      return Boolean.getBoolean("ivf.nativeDiagnostics");
   }

   public static long[] read(long physicsSystemAddress) {
      if (!enabled()) {
         throw new IllegalStateException("Load the pinned diagnostic DLL and enable ivf.nativeDiagnostics");
      } else {
         return readCounters(physicsSystemAddress);
      }
   }

   private static native long[] readCounters(long var0);
}
