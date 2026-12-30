package com.flpv.client.diag;

import com.flpv.FLPV;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.diag.DiagClean;
import com.google.gson.Gson;
import com.mojang.blaze3d.platform.GlUtil;
import io.netty.buffer.Unpooled;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Map.Entry;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.forgespi.language.IModFileInfo;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class ClientCrashes {
   private static final int REPORTS = 5;
   private static final int FAULTS = 20;
   private static final int TRIES = 10;
   private static final long DAY = 86400000L;
   private static final long AGAIN_MS = 20000L;
   private static final long HANG_NS = 12000000000L;
   private static final Gson GSON = new Gson();
   private static final Pattern REPORT = Pattern.compile("crash-.*\\.txt|hs_err_pid\\d+\\.log");
   private static final Pattern MARK = Pattern.compile("client_running_(\\d+)\\.txt");
   private static final AtomicInteger NUMBER = new AtomicInteger();
   private static final List<ClientCrashes.Item> ITEMS = new ArrayList<>();
   private static ClientCrashes.Told told = new ClientCrashes.Told();
   private static volatile boolean dirty;
   private static volatile long lastTick;
   private static volatile String screen = "";
   private static volatile String gpu = "";
   private static Thread render;
   private static int ticks;
   private static int inWorld;
   private static int faults;
   private static String build;

   private ClientCrashes() {
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         lastTick = System.nanoTime();

         try {
            tick();
         } catch (Throwable var2) {
            FLPV.LOGGER.debug("[FLPV] crash digests", var2);
         }
      }
   }

   private static void tick() {
      if (render == null) {
         render = Thread.currentThread();
         gpu = GlUtil.getRenderer() + "; " + GlUtil.getOpenGLVersion();
         Thread var0 = new Thread(ClientCrashes::watch, "flpv-client-diag");
         var0.setDaemon(true);
         var0.setPriority(1);
         var0.start();
      }

      if (++ticks % 20 == 0) {
         Minecraft var1 = Minecraft.getInstance();
         screen = var1.screen != null ? var1.screen.getClass().getName() : (var1.level != null ? "в игре" : "меню");
         if (var1.player != null && var1.getConnection() != null && !var1.hasSingleplayerServer()) {
            inWorld++;
            if (inWorld == 15 || inWorld == 60 || inWorld == 180) {
               AppsClient.send(
                  "diag", 2, var0x -> var0x.writeUtf(cut(build() + " | куча " + (Runtime.getRuntime().maxMemory() >> 20) + " | " + gpu, 160), 200)
               );
            }

            if (inWorld >= 15 && inWorld % 2 == 0) {
               send();
            }
         } else {
            inWorld = 0;
         }
      }
   }

   private static void send() {
      long var0 = System.currentTimeMillis();
      ClientCrashes.Item var2 = null;
      synchronized (ITEMS) {
         for (ClientCrashes.Item var5 : ITEMS) {
            if (var5.tries < 10 && var0 - var5.sent >= 20000L) {
               var2 = var5;
               break;
            }
         }
      }

      if (var2 != null) {
         var2.tries++;
         var2.sent = var0;
         byte[] var8 = body(var2, var0);
         if (var8 != null) {
            AppsClient.send("diag", 1, var1 -> var1.writeBytes(var8));
         }
      }
   }

   private static byte[] body(ClientCrashes.Item var0, long var1) {
      String var3 = var0.d.stack;

      for (int var4 = 0; var4 < 6; var4++) {
         FriendlyByteBuf var5 = new FriendlyByteBuf(Unpooled.buffer());

         byte[] var8;
         try {
            var5.writeVarInt(var0.number);
            var5.writeUtf(var0.d.kind);
            var5.writeVarLong(Math.max(0L, (var1 - var0.at) / 1000L));
            var5.writeUtf(var0.d.title);
            var5.writeUtf(var0.d.error);
            var5.writeUtf(var3);
            var5.writeUtf(var0.d.screen);
            var5.writeUtf(var0.d.gpu);
            var5.writeUtf(var0.d.info);
            var5.writeUtf(cut(build(), 150));
            int var6 = var5.readableBytes() - 8192;
            if (var6 > 0) {
               int var12 = Math.max(1, var3.getBytes(StandardCharsets.UTF_8).length);
               var3 = var3.substring(0, Math.max(0, var3.length() - (int)((long)var6 * var3.length() / var12) - 16));
               continue;
            }

            byte[] var7 = new byte[var5.readableBytes()];
            var5.readBytes(var7);
            var8 = var7;
         } finally {
            var5.release();
         }

         return var8;
      }

      return null;
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         int var2 = var1.readVarInt();
         synchronized (ITEMS) {
            Iterator var4 = ITEMS.iterator();

            while (var4.hasNext()) {
               ClientCrashes.Item var5 = (ClientCrashes.Item)var4.next();
               if (var5.number == var2) {
                  var4.remove();
                  if (var5.file != null) {
                     told.files.put(var5.file, System.currentTimeMillis());
                     dirty = true;
                  }

                  return;
               }
            }
         }
      }
   }

   static void fault(String var0, Throwable var1) {
      if (faults < 20) {
         faults++;
         DiagClean.Digest var2 = new DiagClean.Digest();
         var2.kind = "fault";
         var2.title = var0;
         var2.error = String.valueOf(var1);
         StringBuilder var3 = new StringBuilder();
         frames(var3, var1.getStackTrace(), 40);

         for (Throwable var4 = var1.getCause(); var4 != null && var3.length() < 4500; var4 = var4.getCause() == var4 ? null : var4.getCause()) {
            var3.append("Caused by: ").append(var4).append('\n');
            frames(var3, var4.getStackTrace(), 15);
         }

         var2.stack = var3.toString();
         var2.screen = screen;
         var2.gpu = gpu;
         var2.info = memory();
         ClientCrashes.Item var8 = new ClientCrashes.Item(System.currentTimeMillis(), var2, null);
         synchronized (ITEMS) {
            ITEMS.add(var8);
         }
      }
   }

   private static void frames(StringBuilder var0, StackTraceElement[] var1, int var2) {
      for (int var3 = 0; var3 < Math.min(var2, var1.length); var3++) {
         var0.append("at ")
            .append(var1[var3].getClassName())
            .append('.')
            .append(var1[var3].getMethodName())
            .append('(')
            .append(var1[var3].getFileName())
            .append(':')
            .append(var1[var3].getLineNumber())
            .append(")\n");
      }
   }

   private static String memory() {
      Runtime var0 = Runtime.getRuntime();
      return "куча "
         + (var0.totalMemory() - var0.freeMemory() >> 20)
         + " из "
         + (var0.maxMemory() >> 20)
         + " МБ; java "
         + System.getProperty("java.version")
         + "; "
         + System.getProperty("os.name");
   }

   private static String build() {
      if (build != null) {
         return build;
      } else {
         StringBuilder var0 = new StringBuilder();

         for (String var4 : new String[]{"flpv", "ivf", "fullfud"}) {
            try {
               IModFileInfo var5 = ModList.get().getModFileById(var4);
               if (var5 != null) {
                  var0.append(var0.length() == 0 ? "" : ", ").append(var4).append(' ').append(Files.size(var5.getFile().getFilePath()));
               }
            } catch (Exception var6) {
               var0.append(' ').append(var4).append(" ?");
            }
         }

         return build = var0.toString();
      }
   }

   private static String cut(String var0, int var1) {
      return var0.length() > var1 ? var0.substring(0, var1) : var0;
   }

   private static Path dir() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv");
   }

   private static void watch() {
      try {
         scan();
      } catch (Throwable var4) {
         FLPV.LOGGER.warn("[FLPV] the crash reports were not read: {}", var4.toString());
      }

      Path var0 = dir().resolve("client_running_" + ProcessHandle.current().pid() + ".txt");
      Runtime.getRuntime().addShutdownHook(new Thread(() -> {
         save();

         try {
            Files.deleteIfExists(var0);
         } catch (Exception var2) {
         }
      }, "flpv-client-diag-end"));
      long var1 = System.currentTimeMillis();

      while (true) {
         try {
            Thread.sleep(10000L);
            save();
            mark(var0, var1);
         } catch (InterruptedException var5) {
            return;
         } catch (Throwable var6) {
         }
      }
   }

   private static void mark(Path var0, long var1) throws IOException {
      long var3 = System.nanoTime() - lastTick;
      StringBuilder var5 = new StringBuilder(256);
      var5.append("at=")
         .append(System.currentTimeMillis())
         .append("\nscreen=")
         .append(screen)
         .append("\nhang=")
         .append(var3 > 12000000000L ? var3 / 1000000000L : 0L)
         .append("\ngpu=")
         .append(gpu)
         .append("\ninfo=")
         .append(memory())
         .append("; играл ")
         .append((System.currentTimeMillis() - var1) / 60000L)
         .append(" мин\n");
      Thread var6 = render;
      if (var3 > 12000000000L && var6 != null) {
         var5.append("stack:\n");
         frames(var5, var6.getStackTrace(), 60);
      }

      Files.createDirectories(var0.getParent());
      Files.writeString(var0, var5, StandardCharsets.UTF_8);
   }

   private static void save() {
      if (dirty) {
         dirty = false;

         try {
            String var0;
            synchronized (ITEMS) {
               var0 = GSON.toJson(told);
            }

            Files.createDirectories(dir());
            Files.writeString(dir().resolve("client_diag.json"), var0, StandardCharsets.UTF_8);
         } catch (Exception var4) {
         }
      }
   }

   private static List<String> lines(Path var0) throws IOException {
      List var2;
      try (InputStream var1 = Files.newInputStream(var0)) {
         var2 = new String(var1.readNBytes(700000), StandardCharsets.UTF_8).lines().toList();
      }

      return var2;
   }

   private static void scan() throws IOException {
      Path var0 = dir().resolve("client_diag.json");
      boolean var1 = !Files.exists(var0);
      if (!var1) {
         try (BufferedReader var2 = Files.newBufferedReader(var0, StandardCharsets.UTF_8)) {
            ClientCrashes.Told var3 = (ClientCrashes.Told)GSON.fromJson(var2, ClientCrashes.Told.class);
            if (var3 != null && var3.files != null) {
               told = var3;
            }
         } catch (Exception var24) {
            var1 = true;
         }
      }

      long var25 = System.currentTimeMillis();
      long var4 = var25 - (var1 ? 3L : 14L) * 86400000L;
      synchronized (ITEMS) {
         told.files.values().removeIf(var2x -> var2x == null || var25 - var2x > 2592000000L);
      }

      dirty = true;
      Path var26 = FMLPaths.GAMEDIR.get();
      TreeMap<Long, Path> var7 = new TreeMap<>(Comparator.reverseOrder());

      for (Path var11 : new Path[]{var26.resolve("crash-reports"), var26}) {
         if (Files.isDirectory(var11)) {
            try (Stream<Path> var12 = Files.list(var11)) {
               for (Path var14 : (Iterable<Path>)var12::iterator) {
                  if (REPORT.matcher(var14.getFileName().toString()).matches()) {
                     long var15 = Files.getLastModifiedTime(var14).toMillis();
                     if (var15 > var4 && var15 < var25) {
                        var7.put(var15, var14);
                     }
                  }
               }
            }
         }
      }

      int var27 = 0;

      for (Entry<Long, Path> var29 : var7.entrySet()) {
         String var30 = ((Path)var29.getValue()).getFileName().toString();
         synchronized (ITEMS) {
            if (told.files.containsKey(var30)) {
               continue;
            }
         }

         if (var27 >= 5) {
            break;
         }

         DiagClean.Digest var32 = var30.startsWith("hs_err") ? DiagClean.jvm(lines((Path)var29.getValue())) : DiagClean.game(lines((Path)var29.getValue()));
         if (!var32.title.isBlank() || !var32.error.isBlank() || !var32.stack.isBlank()) {
            var27++;
            add(new ClientCrashes.Item((Long)var29.getKey(), var32, var30));
         }
      }

      gone(var7);
   }

   private static void add(ClientCrashes.Item var0) {
      synchronized (ITEMS) {
         ITEMS.add(var0);
      }
   }

   private static void gone(Map<Long, Path> var0) throws IOException {
      if (Files.isDirectory(dir())) {
         List<Path> var1;
         try (Stream<Path> var2 = Files.list(dir())) {
            var1 = var2.filter(var0x -> MARK.matcher(var0x.getFileName().toString()).matches()).toList();
         }

         for (Path var3 : var1) {
            Matcher var4 = MARK.matcher(var3.getFileName().toString());
            if (var4.matches()) {
               long var5 = Long.parseLong(var4.group(1));
               if (var5 != ProcessHandle.current().pid()
                  && !ProcessHandle.of(var5).map(var0x -> var0x.info().command().orElse("").contains("java")).orElse(false)) {
                  List<String> var7 = lines(var3);
                  Files.deleteIfExists(var3);
                  DiagClean.Digest var8 = new DiagClean.Digest();
                  long var9 = 0L;
                  long var11 = 0L;
                  StringBuilder var13 = new StringBuilder();
                  boolean var14 = false;

                  for (String var16 : var7) {
                     if (var14) {
                        var13.append(var16).append('\n');
                     } else if (var16.startsWith("at=")) {
                        var9 = Long.parseLong(var16.substring(3));
                     } else if (var16.startsWith("screen=")) {
                        var8.screen = var16.substring(7);
                     } else if (var16.startsWith("hang=")) {
                        var11 = Long.parseLong(var16.substring(5));
                     } else if (var16.startsWith("gpu=")) {
                        var8.gpu = var16.substring(4);
                     } else if (var16.startsWith("info=")) {
                        var8.info = var16.substring(5);
                     } else if (var16.equals("stack:")) {
                        var14 = true;
                     }
                  }

                  if (var9 != 0L && System.currentTimeMillis() - var9 <= 1209600000L) {
                     boolean var22 = false;

                     for (long var17 : var0.keySet()) {
                        var22 |= Math.abs(var17 - var9) < 90000L;
                     }

                     if (!var22) {
                        var8.kind = "gone";
                        var8.title = var11 > 0L
                           ? "игра зависла на " + var11 + " с и была закрыта"
                           : "игра исчезла без отчёта (закрыта снаружи, убита системой, выключен ПК)";
                        var8.error = var11 > 0L ? "Зависание" : "Без отчёта, экран " + var8.screen;
                        var8.stack = var13.toString();
                        add(new ClientCrashes.Item(var9, var8, var3.getFileName() + "_" + var9));
                     }
                  }
               }
            }
         }
      }
   }

   private static final class Item {
      final int number = ClientCrashes.NUMBER.incrementAndGet();
      final long at;
      final DiagClean.Digest d;
      final String file;
      int tries;
      long sent;

      Item(long var1, DiagClean.Digest var3, String var4) {
         this.at = var1;
         this.d = DiagClean.checked(var3);
         this.file = var4;
      }
   }

   private static final class Told {
      int version = 1;
      TreeMap<String, Long> files = new TreeMap<>();
   }
}
