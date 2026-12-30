package ivf.physics.backend;

public final class NativeBodyReads {
   public static final int STRIDE = 13;
   private static final boolean AVAILABLE = probe();

   private NativeBodyReads() {
   }

   private static native void read0(long[] var0, int var1, double[] var2);

   private static boolean probe() {
      if (!Boolean.parseBoolean(System.getProperty("ivf.batchedBodyReads", "true"))) {
         return false;
      } else {
         JoltRuntime.initialize();

         try {
            read0(new long[0], 0, new double[0]);
            return true;
         } catch (UnsatisfiedLinkError var1) {
            return false;
         }
      }
   }

   public static boolean available() {
      return AVAILABLE;
   }

   public static void read(long[] bodyVas, int count, double[] store) {
      if (count >= 0 && count <= bodyVas.length && count * 13L <= store.length) {
         read0(bodyVas, count, store);
      } else {
         throw new IllegalArgumentException("Body read batch");
      }
   }
}
