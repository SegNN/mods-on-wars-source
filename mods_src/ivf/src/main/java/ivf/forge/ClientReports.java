package ivf.forge;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.network.Connection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "ivf"
)
public final class ClientReports {
   private static final Logger LOG = LoggerFactory.getLogger("ivf.client-reports");
   public static final String FILE = "ivf-client-reports.log";
   private static final String VERSION = "1";
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf", "client_reports"), () -> "1", NetworkRegistry.acceptMissingOr("1"), NetworkRegistry.acceptMissingOr("1")
   );
   static final int SHORT = 200;
   static final int LONG = 600;
   static final int STACK = 8000;
   static final int FREEZE_BURST = 10;
   static final int FREEZE_REFILL_SECONDS = 20;
   static final long MAX_BYTES = 33554432L;
   private static final boolean ACCEPT = !"off".equalsIgnoreCase(System.getProperty("ivf.clientReports", ""));
   private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
   private static final Map<UUID, ClientReports.Sender> SENDERS = new HashMap<>();
   private static ExecutorService writer;
   private static Path file;
   private static volatile boolean failed;

   private ClientReports() {
   }

   public static void register() {
      CHANNEL.messageBuilder(ClientReports.Machine.class, 0, NetworkDirection.PLAY_TO_SERVER)
         .encoder((m, b) -> {
            b.writeUtf(cut(m.cpu(), 200), 200);
            b.writeVarInt(m.cores());
            b.writeVarInt(m.threads());
            b.writeVarLong(m.ramMb());
            b.writeVarLong(m.heapMb());
            b.writeUtf(cut(m.gpu(), 600), 600);
            b.writeUtf(cut(m.gl(), 200), 200);
            b.writeUtf(cut(m.os(), 200), 200);
            b.writeUtf(cut(m.java(), 200), 200);
            b.writeUtf(cut(m.settings(), 600), 600);
         })
         .decoder(
            b -> new ClientReports.Machine(
               b.readUtf(200),
               b.readVarInt(),
               b.readVarInt(),
               b.readVarLong(),
               b.readVarLong(),
               b.readUtf(600),
               b.readUtf(200),
               b.readUtf(200),
               b.readUtf(200),
               b.readUtf(600)
            )
         )
         .consumerMainThread((m, c) -> machine(((Context)c.get()).getSender(), m))
         .add();
      CHANNEL.messageBuilder(ClientReports.Freeze.class, 1, NetworkDirection.PLAY_TO_SERVER)
         .encoder((f, b) -> {
            b.writeVarInt(f.ms());
            b.writeVarInt(f.gcMs());
            b.writeVarInt(f.fpsBefore());
            b.writeBoolean(f.focused());
            b.writeVarInt(f.ivfEntities());
            b.writeVarInt(f.entities());
            b.writeVarInt(f.particles());
            b.writeVarInt(f.ping());
            b.writeUtf(cut(f.riding(), 200), 200);
            b.writeUtf(cut(f.states(), 200), 200);
            b.writeUtf(cut(f.ivfMethods(), 600), 600);
            b.writeUtf(cut(f.stack(), 8000), 8000);
         })
         .decoder(
            b -> new ClientReports.Freeze(
               b.readVarInt(),
               b.readVarInt(),
               b.readVarInt(),
               b.readBoolean(),
               b.readVarInt(),
               b.readVarInt(),
               b.readVarInt(),
               b.readVarInt(),
               b.readUtf(200),
               b.readUtf(200),
               b.readUtf(600),
               b.readUtf(8000)
            )
         )
         .consumerMainThread((f, c) -> freeze(((Context)c.get()).getSender(), f))
         .add();
      CHANNEL.messageBuilder(ClientReports.Frames.class, 2, NetworkDirection.PLAY_TO_SERVER)
         .encoder((f, b) -> {
            b.writeVarInt(f.seconds());
            b.writeVarInt(f.frames());
            b.writeFloat(f.fpsMedian());
            b.writeFloat(f.fpsLow());
            b.writeFloat(f.worstMs());
            b.writeVarInt(f.over50());
            b.writeVarInt(f.over100());
            b.writeVarInt(f.ivfEntities());
         })
         .decoder(
            b -> new ClientReports.Frames(
               b.readVarInt(), b.readVarInt(), b.readFloat(), b.readFloat(), b.readFloat(), b.readVarInt(), b.readVarInt(), b.readVarInt()
            )
         )
         .consumerMainThread((f, c) -> frames(((Context)c.get()).getSender(), f))
         .add();
   }

   public static boolean serverTakes(Connection connection) {
      return connection != null && CHANNEL.isRemotePresent(connection);
   }

   private static void machine(ServerPlayer player, ClientReports.Machine m) {
      if (ACCEPT && player != null) {
         ClientReports.Sender sender = sender(player);
         if (sender.machines++ < 1) {
            write(
               String.format(
                  Locale.ROOT,
                  "%s %s MACHINE cpu \"%s\" %d cores %d threads, RAM %d MB, heap max %d MB | GPU %s | GL %s | %s | Java %s | %s",
                  STAMP.format(LocalDateTime.now()),
                  name(player),
                  clean(m.cpu()),
                  m.cores(),
                  m.threads(),
                  m.ramMb(),
                  m.heapMb(),
                  clean(m.gpu()),
                  clean(m.gl()),
                  clean(m.os()),
                  clean(m.java()),
                  clean(m.settings())
               )
            );
         }
      }
   }

   private static void freeze(ServerPlayer player, ClientReports.Freeze f) {
      if (ACCEPT && player != null && f.ms() >= 0 && f.ms() <= 3600000) {
         ClientReports.Sender sender = sender(player);
         long now = System.nanoTime();
         sender.tokens = Math.min(10.0, sender.tokens + (now - sender.refilled) / 1.0E9 / 20.0);
         sender.refilled = now;
         if (sender.tokens < 1.0) {
            sender.dropped++;
         } else {
            sender.tokens--;
            StringBuilder text = new StringBuilder();
            text.append(
               String.format(
                  Locale.ROOT,
                  "%s %s FREEZE %d ms, fps before %d, gc %d ms, %s, IVF entities %d of %d, particles %d, ping %d ms%s",
                  STAMP.format(LocalDateTime.now()),
                  name(player),
                  f.ms(),
                  f.fpsBefore(),
                  f.gcMs(),
                  f.focused() ? "focused" : "in background",
                  f.ivfEntities(),
                  f.entities(),
                  f.particles(),
                  f.ping(),
                  f.riding().isEmpty() ? "" : ", riding " + clean(f.riding())
               )
            );
            if (sender.dropped > 0) {
               text.append(", ").append(sender.dropped).append(" freezes not written before (limit)");
               sender.dropped = 0;
            }

            text.append("\n  render thread ").append(clean(f.states())).append(" | first IVF method ").append(clean(f.ivfMethods()));

            for (String line : f.stack().split("\n", 80)) {
               if (!line.isBlank()) {
                  text.append(!line.contains(" of the samples") && !line.startsWith("waits on") ? "\n    at " : "\n  ").append(clean(line));
               }
            }

            write(text.toString());
         }
      }
   }

   private static void frames(ServerPlayer player, ClientReports.Frames f) {
      if (ACCEPT && player != null) {
         ClientReports.Sender sender = sender(player);
         long now = System.nanoTime();
         if (sender.lastFrames == Long.MIN_VALUE || now - sender.lastFrames >= 60000000000L) {
            sender.lastFrames = now;
            write(
               String.format(
                  Locale.ROOT,
                  "%s %s FRAMES %d s: %d frames, fps median %.0f, 1%% low %.0f, worst %.0f ms, over 50 ms %d, over 100 ms %d, IVF entities %d",
                  STAMP.format(LocalDateTime.now()),
                  name(player),
                  f.seconds(),
                  f.frames(),
                  f.fpsMedian(),
                  f.fpsLow(),
                  f.worstMs(),
                  f.over50(),
                  f.over100(),
                  f.ivfEntities()
               )
            );
         }
      }
   }

   @SubscribeEvent
   public static void left(PlayerLoggedOutEvent event) {
      SENDERS.remove(event.getEntity().getUUID());
   }

   private static ClientReports.Sender sender(ServerPlayer player) {
      return SENDERS.computeIfAbsent(player.getUUID(), id -> new ClientReports.Sender());
   }

   private static String name(ServerPlayer player) {
      return player.getGameProfile().getName();
   }

   static String cut(String text, int limit) {
      if (text == null) {
         return "";
      } else {
         return text.length() <= limit ? text : text.substring(0, limit);
      }
   }

   static String clean(String text) {
      StringBuilder out = new StringBuilder(text.length());

      for (int i = 0; i < text.length(); i++) {
         char c = text.charAt(i);
         out.append(Character.isISOControl(c) ? ' ' : c);
      }

      return out.toString();
   }

   private static synchronized void write(String entry) {
      if (!failed) {
         if (writer == null) {
            file = FMLPaths.GAMEDIR.get().resolve("logs").resolve("ivf-client-reports.log");
            writer = Executors.newSingleThreadExecutor(r -> {
               Thread t = new Thread(r, "IVF client reports");
               t.setDaemon(true);
               return t;
            });
            LOG.info("IVF client reports: {}", file.toAbsolutePath());
         }

         writer.execute(() -> {
            try {
               Files.createDirectories(file.getParent());
               if (Files.exists(file) && Files.size(file) > 33554432L) {
                  Files.move(file, file.resolveSibling("ivf-client-reports.log.old"), StandardCopyOption.REPLACE_EXISTING);
               }

               try (BufferedWriter out = Files.newBufferedWriter(file, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
                  out.write(entry);
                  out.newLine();
               }
            } catch (IOException var6) {
               if (!failed) {
                  LOG.warn("IVF client reports: cannot write {}: {}", file, var6.toString());
               }

               failed = true;
            }
         });
      }
   }

   public record Frames(int seconds, int frames, float fpsMedian, float fpsLow, float worstMs, int over50, int over100, int ivfEntities) {
   }

   public record Freeze(
      int ms,
      int gcMs,
      int fpsBefore,
      boolean focused,
      int ivfEntities,
      int entities,
      int particles,
      int ping,
      String riding,
      String states,
      String ivfMethods,
      String stack
   ) {
   }

   public record Machine(String cpu, int cores, int threads, long ramMb, long heapMb, String gpu, String gl, String os, String java, String settings) {
   }

   private static final class Sender {
      int machines;
      long lastFrames = Long.MIN_VALUE;
      double tokens = 10.0;
      long refilled = System.nanoTime();
      int dropped;
   }
}
