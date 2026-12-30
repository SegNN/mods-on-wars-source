package ivf.forge.vehicle;

import com.sun.management.OperatingSystemMXBean;
import com.sun.management.ThreadMXBean;
import ivf.forge.IvfServerConfig;
import ivf.forge.aircraft.Su25FreeBody;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.humvee.HumveeVariant;
import ivf.humvee.KitCoverage;
import ivf.humvee.TickLoadWindow;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TrackedSpec;
import java.io.IOException;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Supplier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "ivf"
)
public final class ServerLoad {
   private static final Logger LOG = LoggerFactory.getLogger("ivf.performance");
   public static final String FILE = "ivf-performance.log";
   private static final long ROTATE_BYTES = 8388608L;
   private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ROOT);
   private static final int MIN_FLUSH_TICKS = 100;
   private static final TickLoadWindow WINDOW = new TickLoadWindow();
   private static boolean active;
   private static boolean writeFailed;
   private static Path file;
   private static long windowStarted;
   private static long tickStarted;
   private static long entityStarted;
   private static long gcMillis;
   private static long cpuNanos;
   private static Map<String, Long> netBytes = Map.of();
   private static long allocated;

   private ServerLoad() {
   }

   static boolean wanted(boolean dedicated, String property, boolean configured) {
      if ("off".equalsIgnoreCase(property) || "false".equalsIgnoreCase(property)) {
         return false;
      } else {
         return !"on".equalsIgnoreCase(property) && !"true".equalsIgnoreCase(property) ? dedicated && configured : true;
      }
   }

   private static int intervalSeconds() {
      int forced = Integer.getInteger("ivf.perfLog.seconds", 0);
      return forced > 0 ? Math.min(forced, 3600) : IvfServerConfig.performanceLogSeconds();
   }

   private static void warmKits(boolean dedicated) {
      if (dedicated && !"false".equals(System.getProperty("ivf.kitWarmup"))) {
         LinkedHashMap<String, KitCoverage.Models> vehicles = new LinkedHashMap<>();

         for (HumveeVariant variant : HumveeVariant.values()) {
            vehicles.putIfAbsent(variant.family(), new KitCoverage.Models(variant.model(), null, Vec3.ZERO));
         }

         for (TrackedSpec spec : TrackedSpec.all()) {
            TrackedSpec.Model m = spec.model();
            vehicles.putIfAbsent(spec.modelId(), new KitCoverage.Models(m.body(), m.turret(), m.bodyOffset()));
         }

         KitCoverage.warmed();
         Thread thread = new Thread(() -> {
            long began = System.nanoTime();

            for (Entry<String, KitCoverage.Models> vehicle : vehicles.entrySet()) {
               KitCoverage.warm(vehicle.getKey(), vehicle.getValue());
               KitCoverage.warmed();
            }

            LOG.info("IVF kit boxes of {} vehicles made ahead in {} ms", vehicles.size(), (System.nanoTime() - began) / 1000000L);
         }, "IVF kit boxes");
         thread.setDaemon(true);
         thread.setPriority(1);
         thread.start();
      }
   }

   @SubscribeEvent
   public static void starting(ServerStartingEvent event) {
      warmKits(event.getServer().isDedicatedServer());
      active = wanted(event.getServer().isDedicatedServer(), System.getProperty("ivf.perfLog", ""), IvfServerConfig.performanceLog());
      windowStarted = 0L;
      tickStarted = 0L;
      writeFailed = false;
      WINDOW.reset();
      if (active) {
         file = FMLPaths.GAMEDIR.get().resolve("logs").resolve("ivf-performance.log");

         try {
            Files.createDirectories(file.getParent());
            if (!Files.exists(file) || Files.size(file) == 0L) {
               append(legend());
            }
         } catch (IOException var2) {
            complain(var2);
         }

         append("# " + STAMP.format(LocalDateTime.now()) + " server started; one line every " + intervalSeconds() + " s");
         LOG.info("IVF performance log: {} every {} s", file.toAbsolutePath(), intervalSeconds());
      }
   }

   @SubscribeEvent
   public static void stopping(ServerStoppingEvent event) {
      if (active) {
         if (windowStarted != 0L && WINDOW.ticks() >= 100) {
            flush(event.getServer(), System.nanoTime());
         }

         append("# " + STAMP.format(LocalDateTime.now()) + " server stopped");
         active = false;
      }
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent event) {
      if (active) {
         long now = System.nanoTime();
         if (event.phase == Phase.START) {
            tickStarted = now;
         } else {
            if (tickStarted != 0L) {
               WINDOW.endTick(now - tickStarted);
            }

            tickStarted = 0L;
            if (windowStarted == 0L) {
               begin(now);
            } else {
               if (now - windowStarted >= intervalSeconds() * 1000000000L) {
                  flush(event.getServer(), now);
               }
            }
         }
      }
   }

   static void world(long prepareNanos, long solverNanos, long publishNanos, int steps, int worstMicrosteps, int solves, Supplier<String> limiter) {
      if (active) {
         WINDOW.world(prepareNanos, solverNanos, publishNanos, steps, worstMicrosteps, solves, worstMicrosteps > 1 ? limiter.get() : null);
      }
   }

   public static void entityBegin() {
      if (active) {
         entityStarted = System.nanoTime();
      }
   }

   public static void entityEnd(Entity entity) {
      if (active) {
         long spent = System.nanoTime() - entityStarted;
         WINDOW.entity(
            spent, entity instanceof HumveeEntity || entity instanceof Bmp2Entity || entity instanceof AircraftEntity || entity instanceof Su25FreeBody
         );
      }
   }

   public static void restartWindowForTests() {
      begin(System.nanoTime());
      allocated = allocatedBytes();
   }

   public static String windowForTests() {
      long bytes = allocatedBytes() - allocated;
      return WINDOW.summary((System.nanoTime() - windowStarted) / 1.0E9)
         + String.format(Locale.ROOT, " | allocated %.0f KB/tick gc=%d ms", bytes / 1024.0 / Math.max(1, WINDOW.ticks()), collectionMillis() - gcMillis);
   }

   private static long allocatedBytes() {
      return ManagementFactory.getThreadMXBean() instanceof ThreadMXBean bean ? bean.getThreadAllocatedBytes(Thread.currentThread().getId()) : 0L;
   }

   private static void begin(long now) {
      windowStarted = now;
      WINDOW.reset();
      gcMillis = collectionMillis();
      cpuNanos = processCpuNanos();
      netBytes = netTotals();
   }

   private static void flush(MinecraftServer server, long now) {
      double seconds = (now - windowStarted) / 1.0E9;
      StringBuilder text = new StringBuilder();
      text.append(STAMP.format(LocalDateTime.now()))
         .append(String.format(Locale.ROOT, " | %.1f s, %d ticks | players=%d | ", seconds, WINDOW.ticks(), server.getPlayerCount()));
      text.append(WINDOW.summary(seconds)).append(" | ");

      try {
         text.append(describe(VehicleWorld.fleet()));
      } catch (RuntimeException var11) {
         text.append("fleet unknown");
      }

      text.append(" | ");
      long gc = collectionMillis();
      long cpu = processCpuNanos();
      Map<String, Long> net = netTotals();
      text.append(jvm(seconds, gc - gcMillis, cpu >= 0L && cpuNanos >= 0L ? cpu - cpuNanos : -1L)).append(" | ").append(wire(seconds, net, netBytes));
      append(text.toString());
      begin(now);
   }

   static String describe(ServerLoad.Fleet fleet) {
      if (fleet.vehicles() == 0) {
         return "fleet 0";
      } else {
         StringBuilder kinds = new StringBuilder();
         fleet.kinds().entrySet().stream().sorted((a, b) -> {
            int order = Integer.compare(b.getValue(), a.getValue());
            return order != 0 ? order : a.getKey().compareTo(b.getKey());
         }).forEach(item -> {
            if (kinds.length() > 0) {
               kinds.append(", ");
            }

            kinds.append(item.getKey()).append(' ').append(item.getValue());
         });
         return "fleet " + fleet.vehicles() + " vehicles, " + fleet.bodies() + " bodies [" + kinds + "]";
      }
   }

   private static String jvm(double seconds, long gcMillisSpent, long cpuNanosSpent) {
      Runtime runtime = Runtime.getRuntime();
      double usedMb = (runtime.totalMemory() - runtime.freeMemory()) / 1048576.0;
      double maxMb = runtime.maxMemory() / 1048576.0;
      StringBuilder text = new StringBuilder(
         String.format(Locale.ROOT, "heap=%.0f/%.0f MB gc=%d ms (%.1f%%)", usedMb, maxMb, gcMillisSpent, seconds <= 0.0 ? 0.0 : gcMillisSpent / 10.0 / seconds)
      );
      if (cpuNanosSpent >= 0L && seconds > 0.0) {
         text.append(String.format(Locale.ROOT, " cpu=%.2f cores of %d", cpuNanosSpent / 1.0E9 / seconds, runtime.availableProcessors()));
      }

      return text.toString();
   }

   static String wire(double seconds, Map<String, Long> now, Map<String, Long> before) {
      ArrayList<Entry<String, Double>> shares = new ArrayList<>();
      double total = 0.0;

      for (Entry<String, Long> item : now.entrySet()) {
         double rate = Math.max(0L, item.getValue() - before.getOrDefault(item.getKey(), 0L)) / 1024.0 / Math.max(seconds, 1.0E-9);
         if (!(rate <= 0.0)) {
            total += rate;
            shares.add(Map.entry(item.getKey(), rate));
         }
      }

      shares.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
      StringBuilder text = new StringBuilder(String.format(Locale.ROOT, "net %.1f KB/s", total));
      if (!shares.isEmpty()) {
         text.append(" [");

         for (int i = 0; i < Math.min(4, shares.size()); i++) {
            if (i > 0) {
               text.append(", ");
            }

            text.append(String.format(Locale.ROOT, "%s %.1f", shares.get(i).getKey(), shares.get(i).getValue()));
         }

         text.append(']');
      }

      return text.toString();
   }

   private static Map<String, Long> netTotals() {
      HashMap<String, Long> totals = new HashMap<>();

      for (NetStats.Line line : NetStats.report()) {
         if (!line.channel().startsWith("tier.")) {
            totals.put(line.channel(), line.totalBytes());
         }
      }

      return totals;
   }

   private static long collectionMillis() {
      long total = 0L;

      try {
         for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
            total += Math.max(0L, bean.getCollectionTime());
         }

         return total;
      } catch (RuntimeException var4) {
         return 0L;
      }
   }

   private static long processCpuNanos() {
      try {
         return ManagementFactory.getOperatingSystemMXBean() instanceof OperatingSystemMXBean bean ? bean.getProcessCpuTime() : -1L;
      } catch (LinkageError | RuntimeException var2) {
         return -1L;
      }
   }

   private static String legend() {
      return String.join(
         System.lineSeparator(),
         "# IVF performance log: one line per window (default 30 s). Fields, left to right:",
         "#   time | window length | players",
         "#   tps (ticks per second the server managed, 20 at most) | mspt avg/p50/p95/p99/max = milliseconds per server tick, with the part of the slowest tick that vehicles took",
         "#   over50ms = ticks longer than the 50 ms budget (and how many of those vehicles mostly took)",
         "#   vehicles = IVF's average ms per server tick and its share of the tick, = prepare (terrain, holds) + solver (Jolt steps) + publish (poses to players) + entities (vehicle entity ticks)",
         "#   physics steps per tick and the most microsteps the heaviest step needed | entities = all entities' ms per tick, their count, and the vehicles' part",
         "#   fleet = simulated vehicles by kind | heap, garbage collector time (and its share of the window), CPU cores the process used | net = what IVF encoded for the wire per second, by channel",
         "# The ms are the server thread's; garbage collection and other threads are not in them. Lines are appended; at 8 MB the file moves to ivf-performance.log.1."
      );
   }

   private static void append(String line) {
      if (file != null && !writeFailed) {
         try {
            if (Files.exists(file) && Files.size(file) > 8388608L) {
               Files.move(file, file.resolveSibling("ivf-performance.log.1"), StandardCopyOption.REPLACE_EXISTING);
            }

            Files.writeString(file, line + System.lineSeparator(), StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
         } catch (IOException var2) {
            complain(var2);
         }
      }
   }

   private static void complain(IOException failure) {
      writeFailed = true;
      LOG.warn("IVF performance log {} cannot be written, switching it off for this run", file, failure);
   }

   public record Fleet(int vehicles, int bodies, Map<String, Integer> kinds) {
   }
}
