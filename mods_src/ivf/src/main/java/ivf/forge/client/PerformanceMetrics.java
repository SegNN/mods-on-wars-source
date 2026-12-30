package ivf.forge.client;

import com.sun.management.ThreadMXBean;
import java.io.BufferedWriter;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class PerformanceMetrics {
   public static final boolean ENABLED = Boolean.getBoolean("ivf.performanceProfile");
   private static final boolean FPS_BENCHMARK = Boolean.getBoolean("ivf.fpsBenchmark");
   private static final List<long[]> ROWS = new ArrayList<>();
   private static final ThreadMXBean MEMORY;
   private static long last;
   private static long allocated;
   private static long sprites;
   private static long spriteNanos;
   private static long models;
   private static long modelNanos;
   private static long vehicles;
   private static long vehicleNanos;

   private PerformanceMetrics() {
   }

   public static long start() {
      return ENABLED ? System.nanoTime() : 0L;
   }

   public static void particle(long start, boolean model) {
      if (ENABLED) {
         if (model) {
            models++;
            modelNanos = modelNanos + (System.nanoTime() - start);
         } else {
            sprites++;
            spriteNanos = spriteNanos + (System.nanoTime() - start);
         }
      }
   }

   public static void vehicle(long start) {
      if (ENABLED) {
         vehicles++;
         vehicleNanos = vehicleNanos + (System.nanoTime() - start);
      }
   }

   public static void frame(int stage) {
      if (ENABLED) {
         long now = System.nanoTime();
         long bytes = MEMORY == null ? 0L : MEMORY.getThreadAllocatedBytes(Thread.currentThread().getId());
         if (last != 0L && ROWS.size() < 250000 && (!FPS_BENCHMARK || stage >= 0)) {
            ROWS.add(
               new long[]{
                  stage,
                  now - last,
                  sprites,
                  spriteNanos,
                  models,
                  modelNanos,
                  vehicles,
                  vehicleNanos,
                  bytes - allocated,
                  now,
                  FPS_BENCHMARK ? FpsClientBenchmark.stageTick() : -1L
               }
            );
         }

         last = now;
         allocated = bytes;
         vehicleNanos = 0L;
         vehicles = 0L;
         modelNanos = 0L;
         models = 0L;
         spriteNanos = 0L;
         sprites = 0L;
      }
   }

   public static void finish() throws IOException {
      if (ENABLED) {
         Path output = Path.of(System.getProperty("ivf.performanceReport"));
         Files.createDirectories(output);

         try (BufferedWriter writer = Files.newBufferedWriter(output.resolve("frames.csv"))) {
            writer.write("stage,frame_ms,sprites,sprite_ms,models,model_ms,vehicles,vehicle_ms,allocated_bytes,time_ns,stage_tick\n");

            for (long[] r : ROWS) {
               writer.write(
                  String.format(
                     Locale.ROOT,
                     "%d,%.6f,%d,%.6f,%d,%.6f,%d,%.6f,%d,%d,%d%n",
                     r[0],
                     r[1] / 1000000.0,
                     r[2],
                     r[3] / 1000000.0,
                     r[4],
                     r[5] / 1000000.0,
                     r[6],
                     r[7] / 1000000.0,
                     r[8],
                     r[9],
                     r[10]
                  )
               );
            }
         }
      }
   }

   static {
      MEMORY = ENABLED && ManagementFactory.getThreadMXBean() instanceof ThreadMXBean bean ? bean : null;
   }
}
