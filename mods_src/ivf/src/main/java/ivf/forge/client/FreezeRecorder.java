package ivf.forge.client;

import com.mojang.blaze3d.platform.Window;
import ivf.forge.ClientReports;
import java.io.BufferedWriter;
import java.io.IOException;
import java.lang.Thread.State;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.LockSupport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingIn;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.loading.FMLPaths;
import org.lwjgl.opengl.GL11;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import oshi.SystemInfo;
import oshi.hardware.CentralProcessor;
import oshi.hardware.GraphicsCard;
import oshi.hardware.HardwareAbstractionLayer;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class FreezeRecorder {
   private static final Logger LOG = LoggerFactory.getLogger("ivf.freezes");
   public static final String FILE = "ivf-freezes.log";
   static final int DEFAULT_MS = 100;
   static final int SAMPLE_MS = 10;
   static final int MAX_ENTRIES = 300;
   static final int MAX_SAMPLES = 3000;
   static final int STACK_DEPTH = 48;
   static final int SHOWN_STACKS = 3;
   static final long MAX_BYTES = 8388608L;
   static final int SUMMARY_SECONDS = 300;
   static final int SENT_FRAMES = 30;
   private static final int[] HISTOGRAM = new int[1000];
   private static int histogramFrames;
   private static int over50;
   private static int over100;
   private static double worstMs;
   private static long summaryStart;
   private static String glRenderer = "?";
   private static String glVersion = "?";
   private static final boolean ENABLED = !"off".equalsIgnoreCase(System.getProperty("ivf.freezeLog", ""));
   private static final long LIMIT_NANOS = Math.max(20, Integer.getInteger("ivf.freezeLog.ms", 100)) * 1000000L;
   private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
   private static volatile long frameStart;
   private static volatile long frameNumber;
   private static volatile Thread render;
   private static FreezeRecorder.Stall stall;
   private static ExecutorService writer;
   private static Path file;
   private static int entries;
   private static int skippedLoading;
   private static int skippedOver;
   private static long lastGcMillis;
   private static double fpsBefore;
   private static volatile boolean failed;
   private static final boolean TEST = Boolean.getBoolean("ivf.freezeLog.test");
   private static int shownFrames;
   private static List<GarbageCollectorMXBean> collectors;

   private FreezeRecorder() {
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (ENABLED && event.phase == Phase.START && !failed) {
         long now = System.nanoTime();
         Minecraft mc = Minecraft.getInstance();
         if (render == null) {
            start();
         }

         long started = frameStart;
         long spent = now - started;
         long gc = gcMillis();
         if (started != 0L && spent > LIMIT_NANOS) {
            report(mc, spent, gc - lastGcMillis);
         }

         if (started != 0L) {
            count(mc, spent, now);
         }

         lastGcMillis = gc;
         fpsBefore = mc.getFps();
         frameNumber++;
         frameStart = now;
         if (TEST && !loading(mc) && ++shownFrames % 1500 == 0 && shownFrames <= 3000) {
            if (shownFrames == 1500) {
               madeFreeze();
            } else {
               madeLockWait();
            }
         }
      }
   }

   private static void count(Minecraft mc, long spent, long now) {
      if (!loading(mc)) {
         double ms = spent / 1000000.0;
         HISTOGRAM[Math.min(HISTOGRAM.length - 1, (int)(ms * 10.0))]++;
         histogramFrames++;
         if (ms > 50.0) {
            over50++;
         }

         if (ms > 100.0) {
            over100++;
         }

         worstMs = Math.max(worstMs, ms);
         if (summaryStart == 0L) {
            summaryStart = now;
         }

         if (now - summaryStart >= (TEST ? 10 : 300) * 1000000000L) {
            int seconds = (int)Math.round((now - summaryStart) / 1.0E9);
            float median = (float)(1000.0 / Math.max(0.1, quantile(0.5)));
            float low = (float)(1000.0 / Math.max(0.1, quantile(0.99)));
            int ivf = 0;
            if (mc.level != null) {
               for (Entity e : mc.level.entitiesForRendering()) {
                  if (e.getClass().getName().startsWith("ivf.")) {
                     ivf++;
                  }
               }
            }

            ClientReports.Frames frames = new ClientReports.Frames(seconds, histogramFrames, median, low, (float)worstMs, over50, over100, ivf);
            submit(
               String.format(
                  Locale.ROOT,
                  "%s frames over %d s: %d, fps median %.0f, 1%% low %.0f, worst %.0f ms, over 50 ms %d, over 100 ms %d, IVF entities %d",
                  STAMP.format(LocalDateTime.now()),
                  seconds,
                  histogramFrames,
                  median,
                  low,
                  worstMs,
                  over50,
                  over100,
                  ivf
               )
            );
            send(mc, frames);
            Arrays.fill(HISTOGRAM, 0);
            over100 = 0;
            over50 = 0;
            histogramFrames = 0;
            worstMs = 0.0;
            summaryStart = now;
         }
      }
   }

   private static double quantile(double share) {
      long wanted = (long)Math.ceil(share * histogramFrames);
      long seen = 0L;

      for (int i = 0; i < HISTOGRAM.length; i++) {
         seen += HISTOGRAM[i];
         if (seen >= wanted) {
            return (i + 0.5) / 10.0;
         }
      }

      return HISTOGRAM.length / 10.0;
   }

   private static void send(Minecraft mc, Object message) {
      ClientPacketListener connection = mc.getConnection();
      if (connection != null && ClientReports.serverTakes(connection.getConnection())) {
         ClientReports.CHANNEL.sendToServer(message);
      }
   }

   @SubscribeEvent
   public static void joined(LoggingIn event) {
      if (ENABLED) {
         Minecraft mc = Minecraft.getInstance();
         String settings = settings(mc);
         Thread reader = new Thread(
            () -> {
               String cpu = "?";
               String gpu = "?";
               int cores = 0;
               long ram = 0L;

               try {
                  HardwareAbstractionLayer hardware = new SystemInfo().getHardware();
                  CentralProcessor processor = hardware.getProcessor();
                  cpu = processor.getProcessorIdentifier().getName().trim();
                  cores = processor.getPhysicalProcessorCount();
                  ram = hardware.getMemory().getTotal() >> 20;
                  StringBuilder cards = new StringBuilder();

                  for (GraphicsCard card : hardware.getGraphicsCards()) {
                     if (cards.length() > 0) {
                        cards.append("; ");
                     }

                     cards.append(card.getName()).append(' ').append(card.getVRam() >> 20).append(" MB");
                  }

                  if (cards.length() > 0) {
                     gpu = cards.toString();
                  }
               } catch (Throwable var12) {
                  LOG.debug("IVF freeze log: machine not read: {}", var12.toString());
               }

               ClientReports.Machine machine = new ClientReports.Machine(
                  cpu,
                  cores,
                  Runtime.getRuntime().availableProcessors(),
                  ram,
                  Runtime.getRuntime().maxMemory() >> 20,
                  gpu + " | " + glRenderer,
                  glVersion,
                  System.getProperty("os.name") + " " + System.getProperty("os.version") + " " + System.getProperty("os.arch"),
                  System.getProperty("java.runtime.version"),
                  settings
               );
               mc.execute(() -> send(mc, machine));
            },
            "IVF machine report"
         );
         reader.setDaemon(true);
         reader.start();
      }
   }

   private static String settings(Minecraft mc) {
      Options o = mc.options;
      Window window = mc.getWindow();
      return "render distance "
         + o.renderDistance().get()
         + ", simulation "
         + o.simulationDistance().get()
         + ", graphics "
         + o.graphicsMode().get()
         + ", max fps "
         + o.framerateLimit().get()
         + ", vsync "
         + (o.enableVsync().get() ? "on" : "off")
         + ", window "
         + window.getWidth()
         + "x"
         + window.getHeight()
         + (window.isFullscreen() ? " fullscreen" : "")
         + ", particles "
         + o.particles().get()
         + ", shaders "
         + (IrisCompat.shaderPackInUse() ? "on" : "off")
         + ", mods "
         + ModList.get().size()
         + ", IVF "
         + version();
   }

   private static void madeFreeze() {
      try {
         Thread.sleep(250L);
      } catch (InterruptedException var1) {
         Thread.currentThread().interrupt();
      }
   }

   private static void madeLockWait() {
      Object lock = new Object();
      CountDownLatch held = new CountDownLatch(1);
      Thread holder = new Thread(() -> {
         synchronized (lock) {
            held.countDown();

            try {
               Thread.sleep(300L);
            } catch (InterruptedException var5) {
            }
         }
      }, "IVF freeze test holder");
      holder.start();

      try {
         held.await();
      } catch (InterruptedException var6) {
         Thread.currentThread().interrupt();
      }

      synchronized (lock) {
         lock.notifyAll();
      }
   }

   private static void start() {
      render = Thread.currentThread();
      file = FMLPaths.GAMEDIR.get().resolve("logs").resolve("ivf-freezes.log");
      writer = Executors.newSingleThreadExecutor(r -> {
         Thread t = new Thread(r, "IVF freeze log");
         t.setDaemon(true);
         return t;
      });

      String header;
      try {
         header = "# "
            + STAMP.format(LocalDateTime.now())
            + " session started: frames over "
            + LIMIT_NANOS / 1000000L
            + " ms; IVF "
            + version()
            + ", Java "
            + System.getProperty("java.runtime.version")
            + ", "
            + System.getProperty("os.name")
            + " "
            + System.getProperty("os.version")
            + ", "
            + Runtime.getRuntime().availableProcessors()
            + " CPU threads, heap max "
            + Runtime.getRuntime().maxMemory() / 1048576L
            + " MB, GPU "
            + (glRenderer = GL11.glGetString(7937))
            + " ("
            + (glVersion = GL11.glGetString(7938))
            + ")";
      } catch (RuntimeException var3) {
         header = "# " + STAMP.format(LocalDateTime.now()) + " session started";
      }

      String first = header;
      writer.execute(() -> append(first, true));
      Thread watchdog = new Thread(FreezeRecorder::watch, "IVF freeze watchdog");
      watchdog.setDaemon(true);
      watchdog.setPriority(10);
      watchdog.start();
      LOG.info("IVF freeze log: frames over {} ms go to {}", LIMIT_NANOS / 1000000L, file.toAbsolutePath());
   }

   private static String version() {
      return ModList.get().getModContainerById("ivf").map(c -> c.getModInfo().getVersion().toString()).orElse("?");
   }

   private static void watch() {
      ThreadMXBean threads = ManagementFactory.getThreadMXBean();
      long renderId = render.getId();

      while (true) {
         long started = frameStart;
         long number = frameNumber;
         long now = System.nanoTime();
         if (started != 0L && now - started > LIMIT_NANOS / 2L) {
            sample(threads, renderId, number);
            LockSupport.parkNanos(10000000L);
         } else {
            LockSupport.parkNanos(Math.max(1000000L, Math.min(10000000L, started + LIMIT_NANOS / 2L - now)));
         }
      }
   }

   private static void sample(ThreadMXBean threads, long renderId, long number) {
      ThreadInfo info = threads.getThreadInfo(renderId, 48);
      if (info != null && frameNumber == number) {
         ThreadInfo owner = info.getLockOwnerId() >= 0L ? threads.getThreadInfo(info.getLockOwnerId(), 48) : null;
         synchronized (FreezeRecorder.class) {
            if (stall == null || stall.frame != number) {
               stall = new FreezeRecorder.Stall(number);
            }

            if (stall.samples < 3000) {
               stall.samples++;
               List<StackTraceElement> stack = trimmed(info.getStackTrace());
               stall.stacks.computeIfAbsent(stack, k -> new int[1])[0]++;
               stall.states.computeIfAbsent(info.getThreadState(), k -> new int[1])[0]++;
               String first = null;

               for (StackTraceElement element : stack) {
                  if (element.getClassName().startsWith("ivf.")) {
                     first = element.getClassName() + "." + element.getMethodName();
                     break;
                  }
               }

               stall.ivf.computeIfAbsent(first == null ? "(none)" : first, k -> new int[1])[0]++;
               if (owner != null) {
                  StringBuilder text = new StringBuilder("waits on ")
                     .append(info.getLockName())
                     .append(" held by \"")
                     .append(owner.getThreadName())
                     .append("\" ")
                     .append(owner.getThreadState());

                  for (StackTraceElement elementx : owner.getStackTrace()) {
                     text.append("\n        at ").append(elementx);
                  }

                  stall.owners.computeIfAbsent(text.toString(), k -> new int[1])[0]++;
               }
            }
         }
      }
   }

   private static List<StackTraceElement> trimmed(StackTraceElement[] stack) {
      for (int i = 0; i < stack.length; i++) {
         if (stack[i].getClassName().equals("net.minecraft.client.main.Main")) {
            return List.of(Arrays.copyOf(stack, i + 1));
         }
      }

      return List.of(stack);
   }

   private static void report(Minecraft mc, long spent, long gcMillis) {
      FreezeRecorder.Stall taken;
      synchronized (FreezeRecorder.class) {
         taken = stall != null && stall.frame == frameNumber ? stall : null;
         stall = null;
      }

      if (loading(mc)) {
         skippedLoading++;
      } else if (entries >= 300) {
         if (skippedOver++ == 0) {
            submit("# " + STAMP.format(LocalDateTime.now()) + " more than 300 long frames this session; the rest are not written");
         }
      } else {
         entries++;
         StringBuilder text = new StringBuilder();
         text.append(STAMP.format(LocalDateTime.now()))
            .append(String.format(Locale.ROOT, " frame %.0f ms", spent / 1000000.0))
            .append(", fps before ")
            .append(Math.round(fpsBefore))
            .append(", gc ")
            .append(gcMillis)
            .append(" ms")
            .append(", window ")
            .append(mc.isWindowActive() ? "focused" : "in background")
            .append(", screen ")
            .append(mc.screen == null ? "none" : mc.screen.getClass().getSimpleName());
         if (mc.level != null) {
            int vehicles = 0;
            int entities = 0;

            for (Entity e : mc.level.entitiesForRendering()) {
               entities++;
               if (e.getClass().getName().startsWith("ivf.")) {
                  vehicles++;
               }
            }

            text.append(", IVF entities ").append(vehicles).append(" of ").append(entities).append(", particles ").append(mc.particleEngine.countParticles());
            LocalPlayer player = mc.player;
            ClientPacketListener connection = mc.getConnection();
            PlayerInfo info = player != null && connection != null ? connection.getPlayerInfo(player.getUUID()) : null;
            if (info != null) {
               text.append(", ping ").append(info.getLatency()).append(" ms");
            }

            if (player != null && player.getVehicle() != null) {
               text.append(", riding ").append(player.getVehicle().getType().getDescriptionId());
            }

            if (mc.hasSingleplayerServer()) {
               text.append(", singleplayer");
            }
         }

         if (skippedLoading > 0) {
            text.append(", ").append(skippedLoading).append(" loading frames before");
            skippedLoading = 0;
         }

         if (taken != null && taken.samples != 0) {
            text.append("\n  ").append(taken.samples).append(" samples, render thread ");
            taken.states
               .entrySet()
               .stream()
               .sorted((a, b) -> b.getValue()[0] - a.getValue()[0])
               .forEach(s -> text.append(s.getKey()).append(' ').append(percent(s.getValue()[0], taken.samples)).append(' '));
            text.append("\n  first IVF method: ");
            taken.ivf
               .entrySet()
               .stream()
               .sorted((a, b) -> b.getValue()[0] - a.getValue()[0])
               .limit(4L)
               .forEach(s -> text.append(s.getKey()).append(' ').append(percent(s.getValue()[0], taken.samples)).append("  "));
            taken.stacks.entrySet().stream().sorted((a, b) -> b.getValue()[0] - a.getValue()[0]).limit(3L).forEach(s -> {
               text.append("\n  ").append(percent(s.getValue()[0], taken.samples)).append(" of the samples:");

               for (StackTraceElement element : s.getKey()) {
                  text.append("\n    at ").append(element);
               }
            });
            taken.owners
               .entrySet()
               .stream()
               .sorted((a, b) -> b.getValue()[0] - a.getValue()[0])
               .limit(2L)
               .forEach(s -> text.append("\n  ").append(percent(s.getValue()[0], taken.samples)).append(' ').append(s.getKey()));
         } else {
            text.append("\n  no samples (the frame ended before the watchdog looked)");
         }

         submit(text.toString());
         send(mc, freeze(mc, spent, gcMillis, taken));
      }
   }

   private static ClientReports.Freeze freeze(Minecraft mc, long spent, long gcMillis, FreezeRecorder.Stall taken) {
      int ivf = 0;
      int entities = 0;
      int ping = -1;
      String riding = "";
      if (mc.level != null) {
         for (Entity e : mc.level.entitiesForRendering()) {
            entities++;
            if (e.getClass().getName().startsWith("ivf.")) {
               ivf++;
            }
         }
      }

      LocalPlayer player = mc.player;
      ClientPacketListener connection = mc.getConnection();
      PlayerInfo info = player != null && connection != null ? connection.getPlayerInfo(player.getUUID()) : null;
      if (info != null) {
         ping = info.getLatency();
      }

      if (player != null && player.getVehicle() != null) {
         riding = player.getVehicle().getType().getDescriptionId();
      }

      StringBuilder states = new StringBuilder();
      StringBuilder methods = new StringBuilder();
      StringBuilder stack = new StringBuilder();
      if (taken != null && taken.samples > 0) {
         states.append(taken.samples).append(" samples");
         taken.states
            .entrySet()
            .stream()
            .sorted((a, b) -> b.getValue()[0] - a.getValue()[0])
            .forEach(ex -> states.append(' ').append(ex.getKey()).append(' ').append(percent(ex.getValue()[0], taken.samples)));
         taken.ivf
            .entrySet()
            .stream()
            .sorted((a, b) -> b.getValue()[0] - a.getValue()[0])
            .limit(3L)
            .forEach(ex -> methods.append(methods.length() == 0 ? "" : ", ").append(ex.getKey()).append(' ').append(percent(ex.getValue()[0], taken.samples)));
         Entry<List<StackTraceElement>, int[]> top = taken.stacks.entrySet().stream().max((a, b) -> a.getValue()[0] - b.getValue()[0]).orElse(null);
         if (top != null) {
            stack.append(percent(top.getValue()[0], taken.samples)).append(" of the samples:");
            int n = 0;

            for (StackTraceElement element : top.getKey()) {
               if (n++ >= 30) {
                  break;
               }

               stack.append('\n')
                  .append(element.getClassName())
                  .append('.')
                  .append(element.getMethodName())
                  .append('(')
                  .append(
                     element.isNativeMethod()
                        ? "Native Method"
                        : (
                           element.getFileName() == null
                              ? "Unknown Source"
                              : element.getFileName() + (element.getLineNumber() >= 0 ? ":" + element.getLineNumber() : "")
                        )
                  )
                  .append(')');
            }
         }

         if (!taken.owners.isEmpty()) {
            stack.append('\n').append(taken.owners.keySet().iterator().next().lines().findFirst().orElse(""));
         }
      } else {
         states.append("no samples");
      }

      return new ClientReports.Freeze(
         (int)Math.min(2147483647L, spent / 1000000L),
         (int)gcMillis,
         (int)Math.round(fpsBefore),
         mc.isWindowActive(),
         ivf,
         entities,
         mc.level == null ? 0 : particles(mc),
         ping,
         riding,
         states.toString(),
         methods.length() == 0 ? "(none)" : methods.toString(),
         stack.toString()
      );
   }

   private static int particles(Minecraft mc) {
      try {
         return Integer.parseInt(mc.particleEngine.countParticles().trim());
      } catch (NumberFormatException var2) {
         return -1;
      }
   }

   private static String percent(int part, int whole) {
      return Math.round(100.0 * part / whole) + "%";
   }

   private static boolean loading(Minecraft mc) {
      if (mc.level != null && mc.getOverlay() == null) {
         Screen screen = mc.screen;
         return screen instanceof ReceivingLevelScreen
            || screen instanceof LevelLoadingScreen
            || screen instanceof ProgressScreen
            || screen instanceof GenericDirtMessageScreen
            || screen instanceof ConnectScreen;
      } else {
         return true;
      }
   }

   private static long gcMillis() {
      if (collectors == null) {
         collectors = ManagementFactory.getGarbageCollectorMXBeans();
      }

      long total = 0L;

      for (GarbageCollectorMXBean gc : collectors) {
         total += Math.max(0L, gc.getCollectionTime());
      }

      return total;
   }

   private static void submit(String entry) {
      if (writer != null) {
         writer.execute(() -> append(entry, false));
      }
   }

   private static void append(String entry, boolean header) {
      try {
         Files.createDirectories(file.getParent());
         if (Files.exists(file) && Files.size(file) > 8388608L) {
            Files.move(file, file.resolveSibling("ivf-freezes.log.old"), StandardCopyOption.REPLACE_EXISTING);
         }

         try (BufferedWriter out = Files.newBufferedWriter(file, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            out.write(entry);
            out.newLine();
            if (header) {
               out.flush();
            }
         }
      } catch (IOException var7) {
         if (!failed) {
            LOG.warn("IVF freeze log: cannot write {}: {}", file, var7.toString());
         }

         failed = true;
      }
   }

   private static final class Stall {
      final long frame;
      int samples;
      final Map<List<StackTraceElement>, int[]> stacks = new HashMap<>();
      final Map<String, int[]> ivf = new HashMap<>();
      final Map<State, int[]> states = new EnumMap<>(State.class);
      final Map<String, int[]> owners = new LinkedHashMap<>();

      Stall(long frame) {
         this.frame = frame;
      }
   }
}
