package com.flpv.diag;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.ivf.IvfFleet;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.sun.management.GarbageCollectionNotificationInfo;
import com.sun.management.GcInfo;
import java.io.IOException;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryType;
import java.lang.management.MemoryUsage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Stream;
import javax.management.NotificationEmitter;
import javax.management.openmbean.CompositeData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.forgespi.language.IModFileInfo;
import net.minecraftforge.forgespi.language.IModInfo;

public final class FLPVDiag {
   public static final String APP = "diag";
   public static final int C_CRASH = 1;
   public static final int C_HELLO = 2;
   public static final int S_TAKEN = 1;
   public static final int BODY = 8192;
   static final DiagLoad LOAD = new DiagLoad();
   static final DiagErrors ERRORS = new DiagErrors();
   static final DiagTrail TRAIL = new DiagTrail();
   static final DiagMoney MONEY = new DiagMoney();
   static volatile DiagCrashes crashes;
   static volatile DiagCommands commands;
   static volatile DiagWatch watch;
   static volatile boolean on;
   private static volatile MinecraftServer server;
   private static ExecutorService io;
   private static final int KEEP = 10;
   private static final float LOW_TPS = 12.0F;
   private static final long AUTO_MS = 1800000L;
   private static final long SPARE_MS = 1800000L;
   private static final DateTimeFormatter FILE = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss").withZone(ZoneId.of("Europe/Moscow"));
   private static final String[] CHANNELS = new String[]{
      "com.flpv.network.FLPVNetwork",
      "com.flpv.kit.KitNetwork",
      "com.flpv.explosives.network.ExplosivesChannel",
      "com.flpv.breach.BreachNetwork",
      "com.flpv.flashlight.FLPVFlashlightNet",
      "com.flpv.inbound.net.InboundNetwork",
      "com.flpv.scope.FLPVLpvoNet",
      "com.fpsvo.net.SvoNet",
      "ivf.forge.ClientReports",
      "ivf.forge.aircraft.Su25Escape",
      "ivf.forge.aircraft.Su25Network",
      "ivf.forge.aircraft.ah1z.Ah1zNetwork",
      "ivf.forge.aircraft.ah1z.Ah1zWeaponNetwork",
      "ivf.forge.aircraft.airfield.AirfieldNetwork",
      "ivf.forge.aircraft.f16.F16Network",
      "ivf.forge.aircraft.frame.AircraftNetwork",
      "ivf.forge.aircraft.frame.AircraftWarnings",
      "ivf.forge.aircraft.helictl.HelicopterNetwork",
      "ivf.forge.aircraft.loadout.LoadoutNetwork",
      "ivf.forge.aircraft.mi8.Mi8Network",
      "ivf.forge.aircraft.preflight.PreflightNetwork",
      "ivf.forge.aircraft.rotorwash.RotorWashNetwork",
      "ivf.forge.aircraft.weapons.AircraftWeaponNetwork",
      "ivf.forge.fire.OilFires",
      "ivf.forge.launcher.LauncherNetwork",
      "ivf.forge.vehicle.CageNetwork",
      "ivf.forge.vehicle.FlipBackNetwork",
      "ivf.forge.vehicle.HandNetwork",
      "ivf.forge.vehicle.InspectionNetwork",
      "ivf.forge.vehicle.MarkingNetwork",
      "ivf.forge.vehicle.PaintNetwork",
      "ivf.forge.vehicle.RiderKnockdown",
      "ivf.forge.vehicle.StandingNetwork",
      "ivf.forge.vehicle.TowNetwork",
      "ivf.forge.vehicle.TrackedNetwork",
      "ivf.forge.vehicle.VehicleAudioNetwork",
      "ivf.forge.vehicle.VehicleLightsNetwork",
      "ivf.forge.vehicle.VehicleNetwork",
      "ivf.forge.vehicle.VehicleRadio",
      "ivf.forge.vehicle.WeaponNetwork",
      "ivf.forge.vehicle.WelderService"
   };
   private static volatile int afterGc;
   private static boolean stopReport;
   private static long[] net = new long[3];
   private static long[] gcBefore = new long[2];
   private static int minutes;
   private static long lastAuto;
   private static long lastSpare = System.currentTimeMillis();
   private static long born = System.currentTimeMillis();
   private static boolean seenPlayers;
   private static FLPVDiag.Job job;
   private static volatile boolean writing;
   private static final AtomicBoolean LINKING = new AtomicBoolean();
   private static final Set<String> QUIET = Set.of("bub", "nav", "cap", "diag");

   private FLPVDiag() {
   }

   public static Map<String, long[]> sent() {
      return DiagNet.sent();
   }

   public static void boot() {
      if (!on && FMLEnvironment.dist == Dist.DEDICATED_SERVER) {
         try {
            DiagFaults.log = (var0, var1x) -> FLPV.LOGGER.warn("[diag] {}", var0, var1x);
            io = Executors.newSingleThreadExecutor(var0 -> {
               Thread var1x = new Thread(var0, "flpv-diag-io");
               var1x.setDaemon(true);
               var1x.setPriority(1);
               return var1x;
            });
            ERRORS.left = TRAIL::reason;
            ERRORS.attach();
            on = true;
         } catch (Throwable var1) {
            FLPV.LOGGER.warn("[diag] is off", var1);
         }
      }
   }

   static Path dir() {
      return FLPVJson.dir().resolve("diag");
   }

   static Thread serverThread() {
      MinecraftServer var0 = server;
      return var0 == null ? null : var0.getRunningThread();
   }

   static void io(Runnable var0) {
      ExecutorService var1 = io;
      if (var1 != null && !var1.isShutdown()) {
         var1.execute(() -> {
            try {
               var0.run();
            } catch (Throwable var2) {
               DiagFaults.note("io", var2);
            }
         });
      }
   }

   static void started(MinecraftServer var0) {
      if (on) {
         server = var0;
         Path var1 = dir();
         crashes = new DiagCrashes(var1.resolve("client_crashes.jsonl"));
         commands = new DiagCommands(var1.resolve("commands.log"));
         MONEY.load(var1.resolve("money.json"));
         io(crashes::load);
         io(commands::load);
         owners();
         ERRORS.attach();
         DiagNet.readNames(CHANNELS);
         watch = new DiagWatch(LOAD, var0::getPlayerCount);
         watch.target(var0.getRunningThread());
         watch.emergency = () -> write(new DiagReport("поток сервера стоит дольше 45 с", false), null);
         watch.note = var0x -> FLPV.LOGGER.warn("[diag] {}", var0x);
         watch.start();
         DiagHost var2 = DiagHost.read();
         if (var2 != null) {
            FLPV.LOGGER.info("[diag] машина хостинга: {}{}", var2.text(), var2.out() ? ". ПАМЯТЬ КОНЧИЛАСЬ, просите другой узел" : "");
         }

         try {
            gc();
         } catch (Throwable var4) {
            DiagFaults.note("gc", var4);
         }

         FLPV.LOGGER.info("[diag] the profiler runs, /fp diag writes a report into config/flpv/diag");
      }
   }

   private static void owners() {
      HashSet var0 = new HashSet();
      HashMap var1 = new HashMap();
      ModList.get().getMods().forEach(var1x -> var0.add(var1x.getModId()));

      for (IModFileInfo var3 : ModList.get().getModFiles()) {
         try {
            if (!var3.getMods().isEmpty()) {
               String var4 = ((IModInfo)var3.getMods().get(0)).getModId();

               for (String var6 : var3.getFile().getSecureJar().getPackages()) {
                  var1.putIfAbsent(var6, var4);
               }
            }
         } catch (Throwable var7) {
            DiagFaults.note("packages", var7);
         }
      }

      DiagOwner.setUp(var0, var1, FLPV.class.getClassLoader());
   }

   private static void gc() {
      long var0 = ManagementFactory.getRuntimeMXBean().getStartTime();
      HashSet var2 = new HashSet();

      for (MemoryPoolMXBean var4 : ManagementFactory.getMemoryPoolMXBeans()) {
         if (var4.getType() == MemoryType.HEAP) {
            var2.add(var4.getName());
         }
      }

      for (GarbageCollectorMXBean var7 : ManagementFactory.getGarbageCollectorMXBeans()) {
         if (var7 instanceof NotificationEmitter var5) {
            var5.addNotificationListener((var3, var4x) -> {
               try {
                  if (!"com.sun.management.gc.notification".equals(var3.getType())) {
                     return;
                  }

                  GarbageCollectionNotificationInfo var5x = GarbageCollectionNotificationInfo.from((CompositeData)var3.getUserData());
                  GcInfo var6 = var5x.getGcInfo();
                  DiagWatch var7x = watch;
                  if (!DiagWatch.concurrent(var5x.getGcName()) && var7x != null) {
                     var7x.pause(var0 + var6.getStartTime(), var6.getDuration(), var5x.getGcName() + " (" + var5x.getGcCause() + ")");
                  }

                  if (var5x.getGcName().endsWith("Pauses")) {
                     return;
                  }

                  long var8 = 0L;

                  for (Entry var11 : var6.getMemoryUsageAfterGc().entrySet()) {
                     if (var2.contains(var11.getKey())) {
                        var8 += ((MemoryUsage)var11.getValue()).getUsed();
                     }
                  }

                  int var13 = (int)(var8 >> 20);
                  if (var13 > 0 && (afterGc == 0 || var13 < afterGc)) {
                     afterGc = var13;
                  }
               } catch (Throwable var12) {
                  DiagFaults.note("gc", var12);
               }
            }, null, null);
         }
      }
   }

   static void stopping(MinecraftServer var0) {
      if (on && server != null) {
         stopReport = true;
         DiagReport var1 = new DiagReport("остановка сервера", false);
         var1.last = true;

         for (Runnable var3 : var1.parts(var0)) {
            var1.run(var3);
         }

         write(var1, null);
      }
   }

   static void stopped() {
      if (on && server != null) {
         if (!stopReport) {
            DiagReport var0 = new DiagReport("сервер упал", false);
            var0.last = true;
            write(var0, null);
         }

         io(() -> MONEY.save(dir().resolve("money.json")));
         io.shutdown();

         try {
            if (!io.awaitTermination(12L, TimeUnit.SECONDS)) {
               FLPV.LOGGER.warn("[diag] the last report is not finished");
            }
         } catch (InterruptedException var1) {
            Thread.currentThread().interrupt();
         }

         DiagWatch var2 = watch;
         if (var2 != null) {
            var2.finish();
         }

         on = false;
      }
   }

   static void minute(DiagLoad.Minute var0) {
      MinecraftServer var1 = server;
      if (var1 != null) {
         var0.players = var1.getPlayerCount();
         Runtime var2 = Runtime.getRuntime();
         var0.heapMb = (int)(var2.totalMemory() - var2.freeMemory() >> 20);
         var0.heapLowMb = afterGc;
         afterGc = 0;
         long[] var3 = DiagWatch.gcTotals();
         var0.gcMs = (int)(var3[0] - gcBefore[0]);
         var0.gcN = (int)(var3[1] - gcBefore[1]);
         gcBefore = var3;
         long[] var4 = DiagNet.totals();
         var0.outKb = (int)((var4[0] - net[0]) / 61440L);
         var0.wireKb = (int)((var4[1] - net[1]) / 61440L);
         var0.inKb = (int)((var4[2] - net[2]) / 61440L);
         net = var4;

         for (ServerLevel var6 : var1.getAllLevels()) {
            for (Entity var8 : var6.getAllEntities()) {
               var0.entities++;
            }

            var0.chunks = var0.chunks + var6.getChunkSource().getLoadedChunksCount();
            var0.vehicles = var0.vehicles + IvfFleet.vehicles(var6).size();
         }

         DiagWatch var9 = watch;
         if (var9 != null) {
            var0.stallMs = var9.takeMinuteStall();
            var0.top = var9.minuteTop();
         }

         DiagNet.pings(var1.getPlayerList().getPlayers());
         minutes++;
         if (minutes % 10 == 0) {
            DiagNet.mark();
            ERRORS.attach();
         }

         if (minutes % 60 == 1) {
            DiagHoles var10 = DiagHoles.purses();
            io(() -> {
               var10.count();
               MONEY.total(var10.sums[1], var10.sums[2], var10.sums[3], var10.sums[0], var10.treasurySums()[0], var10.treasurySums()[1]);
               MONEY.save(dir().resolve("money.json"));
            });
         }

         seenPlayers = seenPlayers | var0.players > 0;
         long var11 = System.currentTimeMillis();
         if (var0.tps < 12.0F
            && var11 - born > 300000L
            && var11 - lastAuto > 1800000L
            && start("TPS " + Math.round(var0.tps * 10.0F) / 10.0F + " целую минуту", false, null, null)) {
            lastAuto = var11;
            FLPV.LOGGER.warn("[diag] TPS {} for a minute, a report is being written", var0.tps);
         } else if (seenPlayers && var11 - lastSpare > 1800000L && !writing) {
            lastSpare = var11;
            seenPlayers = false;
            DiagReport var12 = new DiagReport("запасная копия, раз в полчаса", false);
            write(var12, "otchet_poslednij.txt", null);
         }
      }
   }

   private static boolean start(String var0, boolean var1, DiagThreads.Shot var2, Function<DiagReport, BiConsumer<Path, Throwable>> var3) {
      if (job == null && !writing && server != null) {
         DiagReport var4 = new DiagReport(var0, var1);
         var4.from = var2;
         job = new FLPVDiag.Job(var4, var4.parts(server), var3 == null ? null : (BiConsumer)var3.apply(var4));
         return true;
      } else {
         return false;
      }
   }

   static void step() {
      FLPVDiag.Job var0 = job;
      if (var0 != null) {
         Runnable var1 = var0.parts.poll();
         if (var1 != null) {
            var0.report.run(var1);
         } else {
            job = null;
            write(var0.report, var0.done);
         }
      }
   }

   private static void write(DiagReport var0, BiConsumer<Path, Throwable> var1) {
      write(var0, "otchet_" + FILE.format(Instant.now()) + ".txt", var1);
   }

   private static void write(DiagReport var0, String var1, BiConsumer<Path, Throwable> var2) {
      writing = true;
      io(
         () -> {
            Path var3 = null;
            Throwable var4 = null;
            long var5 = System.nanoTime();

            try {
               var3 = var0.write(dir(), var1);
               FLPV.LOGGER
                  .info(
                     "[diag] {} written in {} ms, {}",
                     new Object[]{var3.getFileName(), (System.nanoTime() - var5) / 1000000L, DiagCrashes.size(Files.size(var3))}
                  );
               old();
            } catch (Throwable var11) {
               var4 = var11;
               DiagFaults.note("report", var11);
            } finally {
               writing = false;
            }

            if (var2 != null) {
               var2.accept(var3, var4);
            }
         }
      );
   }

   private static void old() throws IOException {
      ArrayList<Path> var0 = new ArrayList<>();

      try (Stream<Path> var1 = Files.list(dir())) {
         var1.filter(var0x -> var0x.getFileName().toString().matches("otchet_\\d.*\\.txt")).sorted().forEach(var0::add);
      }

      for (int var6 = 0; var6 < var0.size() - 10; var6++) {
         Files.deleteIfExists((Path)var0.get(var6));
      }
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("diag")
                        .requires(var0x -> var0x.hasPermission(2)))
                     .executes(var0x -> now((CommandSourceStack)var0x.getSource())))
                  .then(Commands.literal("link").executes(var0x -> last((CommandSourceStack)var0x.getSource()))))
               .then(Commands.literal("heap").executes(var0x -> heap((CommandSourceStack)var0x.getSource()))))
            .then(
               Commands.argument("seconds", IntegerArgumentType.integer(10, 600))
                  .executes(var0x -> dense((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "seconds")))
            )
      );
   }

   private static Component say(String var0, String var1, Object... var2) {
      return new DiagReport.Say(var0, var1, var2).component();
   }

   private static int now(CommandSourceStack var0) {
      if (server != null && on) {
         if (!start("команда, " + var0.getTextName(), true, null, var1 -> answer(var0, var1))) {
            var0.sendFailure(say("busy", "Отчёт уже собирается, подождите"));
            return 0;
         } else {
            var0.sendSuccess(() -> say("started", "Собираю отчёт, это несколько секунд"), false);
            return 1;
         }
      } else {
         var0.sendFailure(say("only_server", "Отчёт пишет только выделенный сервер"));
         return 0;
      }
   }

   private static int heap(CommandSourceStack var0) {
      int var1 = now(var0);
      FLPVDiag.Job var2 = job;
      if (var1 == 1 && var2 != null) {
         var2.report.heap = true;
      }

      return var1;
   }

   private static int dense(CommandSourceStack var0, int var1) {
      DiagWatch var2 = watch;
      if (server != null && on && var2 != null) {
         DiagThreads.Shot var3 = DiagThreads.shot();
         String var4 = var0.getTextName();
         Runnable var5 = () -> server.execute(() -> {
            if (!start("частый профиль " + var1 + " с, " + var4, true, var3, var1xxx -> answer(var0, var1xxx))) {
               var0.sendFailure(say("busy", "Отчёт уже собирается, подождите"));
            }
         });
         if (!var2.dense(var1, var5)) {
            var0.sendFailure(say("busy", "Отчёт уже собирается, подождите"));
            return 0;
         } else {
            var0.sendSuccess(() -> say("dense", "Частый профиль %s с, потом отчёт. Играть можно", var1), false);
            return 1;
         }
      } else {
         var0.sendFailure(say("only_server", "Отчёт пишет только выделенный сервер"));
         return 0;
      }
   }

   private static BiConsumer<Path, Throwable> answer(CommandSourceStack var0, DiagReport var1) {
      return (var2, var3) -> {
         MinecraftServer var4 = server;
         if (var4 != null) {
            String var5 = "?";

            try {
               if (var2 != null) {
                  var5 = DiagCrashes.size(Files.size(var2));
               }
            } catch (Exception var7) {
            }

            String var6 = var5;
            var4.execute(() -> {
               if (var2 == null) {
                  var0.sendFailure(say("failed", "Отчёт не записан: %s", String.valueOf(var3)));
               } else {
                  var0.sendSystemMessage(say("file", "Отчёт записан: config/flpv/diag/%s (%s)", var2.getFileName().toString(), var6));

                  for (DiagReport.Say var6x : var1.digest) {
                     var0.sendSystemMessage(var6x.component());
                  }

                  link(var0, var2);
               }
            });
         }
      };
   }

   private static int last(CommandSourceStack var0) {
      Path var1 = null;
      if (server != null && on && Files.isDirectory(dir())) {
         try (Stream<Path> var2 = Files.list(dir())) {
            var1 = var2.filter(var0x -> var0x.getFileName().toString().matches("otchet_\\d.*\\.txt")).max(Comparator.naturalOrder()).orElse(null);
         } catch (IOException var7) {
            DiagFaults.note("link", var7);
         }
      }

      if (var1 == null) {
         var0.sendFailure(say("nofile", "Отчётов ещё нет: /fp diag"));
         return 0;
      } else {
         var0.sendSystemMessage(say("last", "Последний отчёт: %s", var1.getFileName().toString()));
         link(var0, var1);
         return 1;
      }
   }

   private static void link(CommandSourceStack var0, Path var1) {
      MinecraftServer var2 = server;
      if (var2 != null) {
         if (!LINKING.compareAndSet(false, true)) {
            var0.sendFailure(say("busy", "Отчёт уже собирается, подождите"));
         } else {
            HashSet var3 = new HashSet<>(FLPVUserDataManager.knownPlayers().values());

            for (ServerPlayer var5 : var2.getPlayerList().getPlayers()) {
               var3.add(var5.getGameProfile().getName());
            }

            Path var6 = FLPVUserDataManager.dataDir();
            var0.sendSystemMessage(say("sending", "Отправляю отчёт, сейчас будет ссылка"));
            Thread var7 = new Thread(() -> {
               DiagLink.Sent var5x;
               try {
                  var5x = DiagLink.send(DiagLink.open(Files.readString(var1, StandardCharsets.UTF_8), DiagLink.names(var3, var6)));
               } catch (Throwable var10) {
                  DiagFaults.note("link", var10);
                  var5x = new DiagLink.Sent(null, String.valueOf(var10));
               } finally {
                  LINKING.set(false);
               }

               DiagLink.Sent var6x = var5x;
               if (var6x.url() != null) {
                  FLPV.LOGGER.info("[diag] ссылка на отчёт {}: {}", var1.getFileName(), var6x.url());
               } else {
                  FLPV.LOGGER.warn("[diag] ссылки на отчёт нет: {}", var6x.faults());
               }

               var2.execute(() -> linked(var0, var6x));
            }, "flpv-diag-link");
            var7.setDaemon(true);
            var7.setPriority(1);
            var7.start();
         }
      }
   }

   private static void linked(CommandSourceStack var0, DiagLink.Sent var1) {
      String var2 = var1.url();
      if (var2 == null) {
         var0.sendFailure(say("nolink", "Ссылки нет: %s", var1.faults()));
         var0.sendSystemMessage(say("send", "Скачайте этот файл из панели хостинга и пришлите Claude"));
      } else {
         MutableComponent var3 = Component.literal(var2)
            .withStyle(
               var1x -> var1x.withUnderlined(true)
                  .withClickEvent(new ClickEvent(Action.OPEN_URL, var2))
                  .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, say("open", "Нажмите, чтобы открыть")))
            );
         MutableComponent var4 = Component.literal("[")
            .append(say("copy", "скопировать"))
            .append("]")
            .withStyle(var1x -> var1x.withClickEvent(new ClickEvent(Action.COPY_TO_CLIPBOARD, var2)));
         var0.sendSystemMessage(say("link", "Ссылка на отчёт: %s %s", var3, var4));
         var0.sendSystemMessage(say("give", "Пришлите её Claude. Ники и адреса в ней скрыты, но в общий чат не кидайте"));
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (on && crashes != null && var2.readableBytes() <= 8192) {
         if (var1 == 2) {
            TRAIL.version(var0.getUUID(), DiagClean.clean(var2.readUtf(200), 160));
         } else if (var1 == 1) {
            int var3 = var2.readVarInt();
            DiagClean.Digest var4 = new DiagClean.Digest();
            var4.kind = var2.readUtf(8);
            var4.ago = var2.readVarLong();
            var4.title = var2.readUtf(300);
            var4.error = var2.readUtf(600);
            var4.stack = var2.readUtf(6000);
            var4.screen = var2.readUtf(300);
            var4.gpu = var2.readUtf(400);
            var4.info = var2.readUtf(700);
            String var5 = var2.readUtf(160);
            FLPVApps.send(var0, "diag", 1, var1x -> var1x.writeVarInt(var3));
            boolean var6 = "fault".equals(var4.kind);
            if (crashes.room(var0.getUUID(), var6)) {
               UUID var7 = var0.getUUID();
               String var8 = var0.getGameProfile().getName();
               io(() -> {
                  DiagClean.checked(var4);
                  String var5x = var6 ? "" : TRAIL.crashed(var7, System.currentTimeMillis() - var4.ago * 1000L);
                  crashes.append(crashes.add(var8, var5, var4, var5x));
               });
            }
         }
      }
   }

   public static void act(ServerPlayer var0, String var1) {
      if (on && var0 != null) {
         try {
            TRAIL.act(var0.getUUID(), var1, System.currentTimeMillis());
         } catch (Throwable var3) {
            DiagFaults.note("act", var3);
         }
      }
   }

   public static void app(ServerPlayer var0, String var1, int var2) {
      if (on && !QUIET.contains(var1) && (var2 != 1 || !var1.equals("kpz"))) {
         if (var2 != 1 || !"veh".equals(var1)) {
            act(var0, "приложение " + var1 + " " + var2);
         }
      }
   }

   public static void log(FLPVActionLog.Entry var0) {
      MinecraftServer var1 = server;
      if (on && var1 != null && var0 != null && !var0.auto() && var1.isSameThread()) {
         try {
            ServerPlayer var2 = var1.getPlayerList().getPlayerByName(var0.actor());
            if (var2 != null) {
               act(var2, "журнал: " + var0.action());
            }
         } catch (Throwable var3) {
            DiagFaults.note("log", var3);
         }
      }
   }

   public static void kill(ServerPlayer var0, ServerPlayer var1) {
      if (on && var0 != null && var1 != null) {
         try {
            MONEY.kill(var0.getGameProfile().getName(), var1.getGameProfile().getName());
            act(var0, "убил игрока");
         } catch (Throwable var3) {
            DiagFaults.note("kill", var3);
         }
      }
   }

   public static void seed(String var0, FLPVUserDataManager.UserData var1) {
      if (on) {
         MONEY.seed(var0, var1.dollars, var1.materials, var1.coins);
      }
   }

   public static void money(String var0, FLPVUserDataManager.UserData var1) {
      if (on) {
         try {
            MONEY.observe(var0, var1.dollars, var1.materials, var1.coins);
         } catch (Throwable var3) {
            DiagFaults.note("money", var3);
         }
      }
   }

   public static void saved(Path var0, long var1, int var3) {
      if (on) {
         try {
            DiagFiles.saved(var0.getFileName().toString(), var1, var3);
         } catch (Throwable var5) {
            DiagFaults.note("saved", var5);
         }
      }
   }

   public static void caught(String var0, Throwable var1) {
      if (on) {
         ERRORS.fault(var0, var1);
      }
   }

   private record Job(DiagReport report, Deque<Runnable> parts, BiConsumer<Path, Throwable> done) {
   }
}
