package ivf.forge.client.light;

import java.util.Arrays;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL33;

final class LightProfiler {
   static boolean enabled = Boolean.getBoolean("ivf.lights.profile");
   private static final int RING = 8;
   private static final int MAX_SAMPLES = 4096;
   private static final int[][] QUERIES = new int[LightProfiler.Part.values().length][];
   private static final boolean[][] PENDING = new boolean[LightProfiler.Part.values().length][8];
   private static final int[] SLOT = new int[LightProfiler.Part.values().length];
   private static final int[] OPEN = new int[LightProfiler.Part.values().length];
   private static final long[] CPU_START = new long[LightProfiler.Part.values().length];
   private static final double[][] CPU = new double[LightProfiler.Part.values().length][4096];
   private static final double[][] GPU = new double[LightProfiler.Part.values().length][4096];
   private static final int[] CPU_COUNT = new int[LightProfiler.Part.values().length];
   private static final int[] GPU_COUNT = new int[LightProfiler.Part.values().length];
   private static boolean gpuOpen;

   private LightProfiler() {
   }

   static void reset() {
      Arrays.fill(CPU_COUNT, 0);
      Arrays.fill(GPU_COUNT, 0);
   }

   static void begin(LightProfiler.Part part, boolean gpu) {
      if (enabled) {
         int p = part.ordinal();
         CPU_START[p] = System.nanoTime();
         if (gpu && !gpuOpen) {
            if (QUERIES[p] == null) {
               QUERIES[p] = new int[8];

               for (int i = 0; i < 8; i++) {
                  QUERIES[p][i] = GL15.glGenQueries();
               }
            }

            collect(p);
            int slot = SLOT[p];
            if (!PENDING[p][slot]) {
               GL15.glBeginQuery(35007, QUERIES[p][slot]);
               PENDING[p][slot] = true;
               gpuOpen = true;
               OPEN[p] = slot;
            }
         }
      }
   }

   static void end(LightProfiler.Part part) {
      if (enabled) {
         int p = part.ordinal();
         if (CPU_COUNT[p] < 4096) {
            CPU[p][CPU_COUNT[p]++] = (System.nanoTime() - CPU_START[p]) / 1000000.0;
         }

         if (OPEN[p] >= 0) {
            GL15.glEndQuery(35007);
            gpuOpen = false;
            SLOT[p] = (OPEN[p] + 1) % 8;
            OPEN[p] = -1;
         }
      }
   }

   private static void collect(int p) {
      for (int i = 0; i < 8; i++) {
         if (PENDING[p][i] && GL15.glGetQueryObjecti(QUERIES[p][i], 34919) != 0) {
            long nanos = GL33.glGetQueryObjecti64(QUERIES[p][i], 34918);
            PENDING[p][i] = false;
            if (GPU_COUNT[p] < 4096) {
               GPU[p][GPU_COUNT[p]++] = nanos / 1000000.0;
            }
         }
      }
   }

   static int cpuSamples(LightProfiler.Part part) {
      return CPU_COUNT[part.ordinal()];
   }

   static int gpuSamples(LightProfiler.Part part) {
      return GPU_COUNT[part.ordinal()];
   }

   static double cpuMedian(LightProfiler.Part part) {
      return quantile(CPU[part.ordinal()], CPU_COUNT[part.ordinal()], 0.5);
   }

   static double cpuMax(LightProfiler.Part part) {
      return quantile(CPU[part.ordinal()], CPU_COUNT[part.ordinal()], 1.0);
   }

   static double cpuMean(LightProfiler.Part part) {
      double sum = 0.0;
      int p = part.ordinal();

      for (int i = 0; i < CPU_COUNT[p]; i++) {
         sum += CPU[p][i];
      }

      return CPU_COUNT[p] == 0 ? 0.0 : sum / CPU_COUNT[p];
   }

   static double gpuMedian(LightProfiler.Part part) {
      return quantile(GPU[part.ordinal()], GPU_COUNT[part.ordinal()], 0.5);
   }

   static double gpuP90(LightProfiler.Part part) {
      return quantile(GPU[part.ordinal()], GPU_COUNT[part.ordinal()], 0.9);
   }

   static double quantile(double[] values, int count, double q) {
      if (count == 0) {
         return 0.0;
      } else {
         double[] sorted = Arrays.copyOf(values, count);
         Arrays.sort(sorted);
         return sorted[Math.min(count - 1, (int)Math.floor(q * (count - 1) + 0.5))];
      }
   }

   static {
      Arrays.fill(OPEN, -1);
   }

   static enum Part {
      SCENE,
      GLOW,
      POST;
   }
}
