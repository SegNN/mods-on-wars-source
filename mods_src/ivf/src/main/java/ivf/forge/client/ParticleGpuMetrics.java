package ivf.forge.client;

import ivf.forge.client.particle.SourceParticleModelBatch;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL33;

public final class ParticleGpuMetrics {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.fpsBenchmark");
   private static final int SLOTS = 256;
   private static final int[] START = new int[256];
   private static final int[] END = new int[256];
   private static final int[] STAGE = new int[256];
   private static final boolean[] PENDING = new boolean[256];
   private static final List<long[]> ROWS = new ArrayList<>();
   private static final int[] DRAWS = new int[256];
   private static final String[] RANGE = new String[256];
   private static int next;
   private static int current = -1;
   private static boolean initialized;

   private ParticleGpuMetrics() {
   }

   public static boolean enabled() {
      return ENABLED;
   }

   public static void begin() {
      if (ENABLED) {
         if (!initialized) {
            for (int i = 0; i < 256; i++) {
               START[i] = GL15.glGenQueries();
               END[i] = GL15.glGenQueries();
            }

            initialized = true;
         }

         collect();
         current = beginRange("particle_span");
      }
   }

   private static int beginRange(String label) {
      if (PENDING[next]) {
         return -1;
      } else {
         int slot = next;
         next = (next + 1) % 256;
         STAGE[slot] = FpsClientBenchmark.stage();
         RANGE[slot] = label;
         DRAWS[slot] = 0;
         GL33.glQueryCounter(START[slot], 36392);
         return slot;
      }
   }

   public static int beginSpriteDraw() {
      return ENABLED ? beginRange("source_sprite_draw") : -1;
   }

   public static void endSpriteDraw(int slot) {
      if (slot >= 0) {
         GL33.glQueryCounter(END[slot], 36392);
         PENDING[slot] = true;
      }
   }

   public static void end() {
      if (ENABLED && current >= 0) {
         GL33.glQueryCounter(END[current], 36392);
         PENDING[current] = true;
         DRAWS[current] = SourceParticleModelBatch.draws();
         current = -1;
      }
   }

   private static void collect() {
      for (int i = 0; i < 256; i++) {
         if (PENDING[i] && GL15.glGetQueryObjecti(END[i], 34919) != 0) {
            long nanos = GL33.glGetQueryObjectui64(END[i], 34918) - GL33.glGetQueryObjectui64(START[i], 34918);
            if (STAGE[i] >= 0) {
               ROWS.add(new long[]{STAGE[i], nanos, DRAWS[i], RANGE[i].equals("source_sprite_draw") ? 1L : 0L});
            }

            PENDING[i] = false;
         }
      }
   }

   public static void finish(Path output) throws IOException {
      if (ENABLED) {
         collect();

         try (BufferedWriter writer = Files.newBufferedWriter(output.resolve("particle-gpu.csv"))) {
            writer.write("range,stage,particle_gpu_ms,model_draws\n");

            for (long[] row : ROWS) {
               writer.write(
                  String.format(Locale.ROOT, "%s,%d,%.6f,%d%n", row[3] == 1L ? "source_sprite_draw" : "particle_span", row[0], row[1] / 1000000.0, row[2])
               );
            }
         }

         if (initialized) {
            for (int i = 0; i < 256; i++) {
               GL15.glDeleteQueries(START[i]);
               GL15.glDeleteQueries(END[i]);
            }
         }
      }
   }
}
