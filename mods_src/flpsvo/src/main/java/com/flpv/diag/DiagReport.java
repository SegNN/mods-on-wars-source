package com.flpv.diag;

import com.flpv.apps.FLPVJson;
import com.flpv.convoy.ConvoyRuntime;
import com.flpv.ivf.IvfFleet;
import com.flpv.server.FLPVMaintenance;
import com.flpv.server.FLPVWipe;
import com.fpsvo.campaign.SvoPhases;
import com.sun.management.OperatingSystemMXBean;
import java.io.BufferedWriter;
import java.lang.management.BufferPoolMXBean;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryUsage;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.fml.loading.FMLPaths;

final class DiagReport {
   private static final Pattern JVM_FLAG = Pattern.compile("-X(?:ms|mx|mn|ss)\\w+|-XX:[+-]\\w+|-XX:\\w+=\\d+[kKmMgG%]?");
   private final String reason;
   private final boolean deep;
   boolean last;
   boolean heap;
   private final long asked = System.currentTimeMillis();
   private final List<DiagWorld> worlds = new ArrayList<>();
   private DiagHoles holes;
   private final StringBuilder server = new StringBuilder();
   private long collectNs;
   private long longestNs;
   DiagThreads.Shot from;
   private final List<String> bad = new ArrayList<>();
   private final List<DiagReport.Section> sections = new ArrayList<>();
   final List<DiagReport.Say> digest = new ArrayList<>();

   DiagReport(String var1, boolean var2) {
      this.reason = var1;
      this.deep = var2;
   }

   Deque<Runnable> parts(MinecraftServer var1) {
      ArrayDeque<Runnable> var2 = new ArrayDeque<>();
      var2.add(() -> this.facts(var1));

      for (ServerLevel var4 : var1.getAllLevels()) {
         var2.add(() -> this.worlds.add(DiagWorld.of(var4)));
      }

      var2.add(() -> this.holes = DiagHoles.collect(var1));
      return var2;
   }

   void run(Runnable var1) {
      long var2 = System.nanoTime();

      try {
         var1.run();
      } catch (Throwable var6) {
         DiagFaults.note("collect", var6);
      }

      long var4 = System.nanoTime() - var2;
      this.collectNs += var4;
      this.longestNs = Math.max(this.longestNs, var4);
   }

   private void facts(MinecraftServer var1) {
      this.server
         .append("Дальность прогрузки ")
         .append(var1.getPlayerList().getViewDistance())
         .append(", симуляции ")
         .append(var1.getPlayerList().getSimulationDistance())
         .append(", сжатие пакетов от ")
         .append(var1.getCompressionThreshold())
         .append(" байт, мест ")
         .append(var1.getMaxPlayers())
         .append('\n');
      this.server
         .append("Сложность мира ")
         .append(var1.getWorldData().getDifficulty().getKey())
         .append(", PvP ")
         .append(var1.isPvpAllowed() ? "включено" : "ВЫКЛЮЧЕНО: взрывы и удары игроков не ранят игроков")
         .append(", урон взрывов от сложности ")
         .append(var1.overworld().damageSources().explosion(null, null).scalesWithDifficulty() ? "ЗАВИСИТ" : "не зависит")
         .append('\n');
      if (var1 instanceof DedicatedServer var2) {
         DedicatedServerProperties var3 = var2.getProperties();
         this.server
            .append("server.properties: max-tick-time ")
            .append(var3.maxTickTime)
            .append(", sync-chunk-writes ")
            .append(var3.syncChunkWrites)
            .append(", entity-broadcast-range ")
            .append(var3.entityBroadcastRangePercentage)
            .append("%, network-compression ")
            .append(var3.networkCompressionThreshold)
            .append('\n');
      }

      long var8 = System.currentTimeMillis();
      FLPVWipe.Snapshot var4 = FLPVWipe.snapshot();
      int var5 = SvoPhases.wipeDay(var8);
      this.server
         .append("Вайп: ")
         .append(
            var4.active()
               ? "идёт с "
                  + DiagLoad.CLOCK.format(Instant.ofEpochMilli(var4.startMs()))
                  + " до "
                  + DiagLoad.CLOCK.format(Instant.ofEpochMilli(var4.endMs()))
                  + " МСК, день "
                  + var5
               : "не идёт"
         )
         .append(". Конвоев в пути ")
         .append(ConvoyRuntime.activeCount())
         .append(". Техобслуживание ")
         .append(FLPVMaintenance.active() ? "включено" : "выключено")
         .append(".\n");
      this.server.append("Игроки сейчас: ");

      for (ServerPlayer var7 : var1.getPlayerList().getPlayers()) {
         this.server.append(var7.getGameProfile().getName()).append(" (").append(var7.latency).append(" мс); ");
      }

      this.server.append('\n');
   }

   private void section(String var1, int var2, DiagReport.Body var3) {
      StringBuilder var4 = new StringBuilder(8192);
      long var5 = System.nanoTime();

      try {
         var3.write(var4);
      } catch (Throwable var8) {
         var4.append("\nРАЗДЕЛ НЕ ДОПИСАН: ").append(var8).append('\n');
         DiagFaults.note("section " + var1, var8);
      }

      if (var4.length() > var2) {
         var4.setLength(var2);
         var4.append("\n… раздел обрезан\n");
      }

      this.sections
         .add(new DiagReport.Section(var1 + String.format(Locale.ROOT, "  (собран за %d мс)", (System.nanoTime() - var5) / 1000000L), var4.toString()));
   }

   Path write(Path var1, String var2) throws Exception {
      DiagTrail var3 = FLPVDiag.TRAIL.view();
      DiagMoney var4 = FLPVDiag.MONEY.view();
      DiagWatch var5 = FLPVDiag.watch;
      this.section("1. СЕРВЕР", 120000, this::header);
      this.section("2. НАГРУЗКА", 420000, FLPVDiag.LOAD::write);
      this.section("3. ПРОФИЛЬ (что делал поток сервера)", 1000000, var2x -> this.profile(var2x, var5));
      this.section("4. ПОДВИСАНИЯ", 380000, var1x -> {
         if (var5 != null) {
            var5.writeFreezes(var1x);
         }
      });
      this.section("5. МИР", 300000, this::world);
      if (this.heap) {
         this.section("5А. ПАМЯТЬ JAVA ПО КЛАССАМ", 60000, DiagHeap::write);
      }

      this.section("6. СЕТЬ", 130000, var0 -> {
         DiagShots.write(var0);
         DiagNet.write(var0);
      });
      this.section("7. ОШИБКИ", 700000, var1x -> {
         DiagFiles.crashes(var1x, FMLPaths.GAMEDIR.get(), this.bad);
         FLPVDiag.ERRORS.write(var1x);
      });
      this.section("8. ИГРОКИ: ВЫХОДЫ И ЧТО БЫЛО ПЕРЕД НИМИ", 420000, var1x -> var3.write(var1x, 400));
      this.section("9. ВЫЛЕТЫ КЛИЕНТОВ", 420000, var0 -> {
         if (FLPVDiag.crashes != null) {
            FLPVDiag.crashes.write(var0);
         }
      });
      this.section("10. ДЕНЬГИ И ДЫРЫ", 620000, var2x -> this.holes(var2x, var4));
      this.section("11. ФАЙЛЫ СЕРВЕРА", 120000, var1x -> DiagFiles.write(var1x, List.of(FLPVJson.dir(), FLPVJson.dir().resolveSibling("fpsvo")), this.bad));
      List var6 = this.findings(var3, var4, var5);
      this.digest(var3, var5, var6.size());
      return this.file(var1, var2, var6);
   }

   private Path file(Path var1, String var2, List<String> var3) throws Exception {
      StringBuilder var4 = new StringBuilder(16384);
      var4.append("ОТЧЁТ FPSVO ").append(DiagWatch.STAMP.format(Instant.ofEpochMilli(this.asked))).append(" МСК | ").append(this.reason).append('\n');
      var4.append(
         String.format(
            Locale.ROOT,
            "На потоке сервера собран за %.1f мс, самая длинная часть %.1f мс. Все времена московские. Методы вида m_123_: py -3 -I D:/rabota/fpsvo/tools/srg_names.py <этот файл>\n\n",
            this.collectNs / 1000000.0,
            this.longestNs / 1000000.0
         )
      );

      for (DiagReport.Say var6 : this.digest) {
         var4.append(var6.text()).append('\n');
      }

      var4.append("\n### 0. ПОДОЗРИТЕЛЬНОЕ (").append(var3.size()).append(")\n");

      for (int var14 = 0; var14 < var3.size(); var14++) {
         var4.append(var14 + 1).append(". ").append((String)var3.get(var14)).append('\n');
      }

      DiagFaults.write(var4);
      int var15 = lines(var4) + this.sections.size() + 4;
      StringBuilder var16 = new StringBuilder("\n### СОДЕРЖАНИЕ (строка: раздел)\n");

      for (DiagReport.Section var8 : this.sections) {
         var16.append(var15).append(": ").append(var8.title).append('\n');
         var15 += lines(var8.text) + 2;
      }

      Files.createDirectories(var1);
      Path var17 = var1.resolve(var2 + ".tmp");
      Path var18 = var1.resolve(var2);

      try (BufferedWriter var9 = Files.newBufferedWriter(var17, StandardCharsets.UTF_8)) {
         var9.append(var4).append(var16).append('\n');

         for (DiagReport.Section var11 : this.sections) {
            var9.append("### ").append(var11.title).append('\n').append(var11.text).append('\n');
         }
      }

      Files.move(var17, var18, StandardCopyOption.REPLACE_EXISTING);
      return var18;
   }

   private static int lines(CharSequence var0) {
      int var1 = 0;

      for (int var2 = 0; var2 < var0.length(); var2++) {
         if (var0.charAt(var2) == '\n') {
            var1++;
         }
      }

      return var1;
   }

   private static void bit(StringBuilder var0, String var1, DiagReport.Body var2) {
      try {
         var2.write(var0);
      } catch (Throwable var4) {
         var0.append("[").append(var1).append(": ").append(var4).append("]\n");
         DiagFaults.note(var1, var4);
      }
   }

   private void header(StringBuilder var1) {
      Runtime var2 = Runtime.getRuntime();
      var1.append("Работает ")
         .append(DiagTrail.length(ManagementFactory.getRuntimeMXBean().getUptime()))
         .append(". Ядер ")
         .append(var2.availableProcessors())
         .append(". Java ")
         .append(System.getProperty("java.version"))
         .append(' ')
         .append(System.getProperty("java.vm.name"))
         .append(", ")
         .append(System.getProperty("os.name"))
         .append(' ')
         .append(System.getProperty("os.version"))
         .append(".\n");
      bit(
         var1,
         "версии",
         var0 -> var0.append("Minecraft ")
            .append(FMLLoader.versionInfo().mcVersion())
            .append(", Forge ")
            .append(FMLLoader.versionInfo().forgeVersion())
            .append(", ревизия FLPV ")
            .append("r20261228")
            .append(", IVF API ")
            .append(IvfFleet.apiVersion())
            .append(".\n")
      );
      var1.append("Куча ")
         .append(var2.totalMemory() - var2.freeMemory() >> 20)
         .append(" из ")
         .append(var2.maxMemory() >> 20)
         .append(" МБ (выделено ")
         .append(var2.totalMemory() >> 20)
         .append("). Флаги Java: ");

      for (String var4 : ManagementFactory.getRuntimeMXBean().getInputArguments()) {
         if (JVM_FLAG.matcher(var4).matches()) {
            var1.append(var4).append(' ');
         }
      }

      var1.append('\n');
      bit(
         var1,
         "память",
         var0 -> {
            for (MemoryPoolMXBean var2x : ManagementFactory.getMemoryPoolMXBeans()) {
               MemoryUsage var3 = var2x.getUsage();
               MemoryUsage var4x = var2x.getCollectionUsage();
               if (var3 != null) {
                  var0.append("  ")
                     .append(var2x.getName())
                     .append(": ")
                     .append(var3.getUsed() >> 20)
                     .append(var3.getMax() > 0L ? " из " + (var3.getMax() >> 20) : "")
                     .append(" МБ")
                     .append(var4x == null ? "" : ", после уборки " + (var4x.getUsed() >> 20))
                     .append('\n');
               }
            }

            for (GarbageCollectorMXBean var7 : ManagementFactory.getGarbageCollectorMXBeans()) {
               var0.append("  GC ")
                  .append(var7.getName())
                  .append(": ")
                  .append(var7.getCollectionCount())
                  .append(" раз, ")
                  .append(var7.getCollectionTime())
                  .append(" мс\n");
            }

            for (BufferPoolMXBean var8 : ManagementFactory.getPlatformMXBeans(BufferPoolMXBean.class)) {
               var0.append("  вне кучи ").append(var8.getName()).append(": ").append(var8.getMemoryUsed() >> 20).append(" МБ\n");
            }
         }
      );
      bit(var1, "машина", this::host);
      var1.append((CharSequence)this.server);
      bit(var1, "моды", var0 -> {
         var0.append("\n-- Моды (id, версия, файл, МБ)\n");
         ModList.get().getMods().stream().sorted((var0x, var1x) -> var0x.getModId().compareTo(var1x.getModId())).forEach(var1x -> {
            String var2x = "";
            String var3 = "";

            try {
               Path var4x = var1x.getOwningFile().getFile().getFilePath();
               var2x = var1x.getOwningFile().getFile().getFileName();
               var3 = Files.isRegularFile(var4x) ? String.format(Locale.ROOT, "%.2f (%d байт)", Files.size(var4x) / 1048576.0, Files.size(var4x)) : "";
            } catch (Throwable var5) {
            }

            var0.append(var1x.getModId()).append(" | ").append(var1x.getVersion()).append(" | ").append(var2x).append(" | ").append(var3).append('\n');
         });
      });
   }

   private void host(StringBuilder var1) {
      if (ManagementFactory.getOperatingSystemMXBean() instanceof OperatingSystemMXBean var2) {
         var1.append(
            String.format(
               Locale.ROOT,
               "Процессор сейчас: сервер %.0f%% всех ядер, вся машина %.0f%%; средняя очередь %.2f. Память машины: свободно %d из %d МБ.\n",
               var2.getProcessCpuLoad() * 100.0,
               var2.getCpuLoad() * 100.0,
               var2.getSystemLoadAverage(),
               var2.getFreeMemorySize() >> 20,
               var2.getTotalMemorySize() >> 20
            )
         );
      }

      DiagHost var13 = DiagHost.read();
      if (var13 != null) {
         var1.append("Машина хостинга целиком: ").append(var13.text()).append(".\n");
         if (var13.out()) {
            this.bad
               .add(
                  "На машине хостинга кончилась память: "
                     + var13.text()
                     + ". От этого процесс встаёт целиком и может быть убит без записи в логе; просите другой узел"
               );
         }
      }

      try {
         FileStore var14 = Files.getFileStore(FMLPaths.GAMEDIR.get());
         long var4 = var14.getUsableSpace() >> 20;
         var1.append("Диск: свободно ").append(var4).append(" МБ\n");
         if (var4 < 3000L) {
            this.bad.add("На диске сервера осталось " + var4 + " МБ");
         }
      } catch (Exception var11) {
      }

      for (String var6 : new String[]{
         "/proc/cpuinfo",
         "/proc/loadavg",
         "/sys/fs/cgroup/cpu.max",
         "/sys/fs/cgroup/cpu.stat",
         "/sys/fs/cgroup/cpu/cpu.cfs_quota_us",
         "/sys/fs/cgroup/cpu/cpu.stat",
         "/sys/fs/cgroup/memory.max",
         "/sys/fs/cgroup/memory.current",
         "/sys/fs/cgroup/memory/memory.limit_in_bytes",
         "/proc/pressure/cpu",
         "/proc/pressure/memory",
         "/proc/pressure/io"
      }) {
         try {
            Path var7 = Path.of(var6);
            if (Files.isReadable(var7)) {
               int var8 = 0;

               for (String var10 : Files.readAllLines(var7, StandardCharsets.ISO_8859_1)) {
                  if (!var6.endsWith("cpuinfo") || var10.startsWith("model name") || var10.startsWith("cpu MHz")) {
                     var1.append("  ").append(var6).append(": ").append(DiagClean.clean(var10, 160)).append('\n');
                     if (var10.startsWith("nr_throttled") && Long.parseLong(var10.substring(12).trim()) > 200L) {
                        this.bad.add("Хостинг придерживает процессор контейнера: " + var10 + " (файл " + var6 + ")");
                     }

                     if (++var8 >= (var6.endsWith("cpuinfo") ? 2 : 8)) {
                        break;
                     }
                  }
               }
            }
         } catch (Exception var12) {
         }
      }
   }

   private void profile(StringBuilder var1, DiagWatch var2) throws InterruptedException {
      if (var2 == null) {
         var1.append("Наблюдатель не запущен.\n");
      } else {
         var2.writeCost(var1);
         var1.append("Проценты без пояснения = доля работы потока сервера (пауза между тиками не считается).\n");
         DiagProfile var3 = this.from == null ? null : var2.lastDense();
         if (var3 != null) {
            var1.append("\n===== 3.1 ").append(var3.title).append(" (перед этим отчётом) =====\n");
            var3.write(var1, 0.004, 2600, true);
         }

         DiagProfile var4 = var2.peak();
         var1.append("\n===== 3.2 самый тяжёлый ").append(var4.title).append(" МСК =====\n");
         var4.write(var1, 0.006, var3 == null ? 2600 : 1200, true);
         var1.append("\n===== 3.3 с запуска сервера =====\n");
         var2.all.write(var1, 0.01, 1200, true);
         var1.append("\n===== 3.4 только тики дольше 50 мс =====\n");
         var2.slow.write(var1, 0.01, 1200, true);
         var1.append("\n===== 3.5 потоки процесса =====\n");
         DiagThreads.Shot var5 = this.from;
         if (this.last) {
            var5 = DiagThreads.sinceStart();
         } else if (var5 == null) {
            var5 = DiagThreads.shot();
            Thread.sleep(1500L);
         }

         DiagThreads.write(var1, var5, FLPVDiag.serverThread(), this.last ? 0 : 30);
      }
   }

   private void world(StringBuilder var1) {
      if (this.worlds.isEmpty()) {
         var1.append("Поток сервера не отвечал или сервер уже остановлен: мир не посчитан.\n");
      }

      for (DiagWorld var3 : this.worlds) {
         var3.write(var1);
      }

      try {
         Path var6 = FMLPaths.GAMEDIR.get().resolve("logs").resolve("ivf-performance.log");
         if (Files.exists(var6)) {
            var1.append("\n-- Последние строки logs/ivf-performance.log\n");

            for (String var4 : tail(var6, 40)) {
               var1.append(var4.length() > 900 ? var4.substring(0, 900) + "…" : var4).append('\n');
            }
         }
      } catch (Exception var5) {
         DiagFaults.note("ivf-performance.log", var5);
      }
   }

   static List<String> tail(Path var0, int var1) throws Exception {
      List var8;
      try (FileChannel var2 = FileChannel.open(var0, StandardOpenOption.READ)) {
         long var3 = var2.size();
         int var5 = (int)Math.min(var3, 200000L);
         ByteBuffer var6 = ByteBuffer.allocate(var5);

         while (var6.hasRemaining() && var2.read(var6, var3 - var5 + var6.position()) > 0) {
         }

         List var7 = new String(var6.array(), 0, var6.position(), StandardCharsets.UTF_8).lines().toList();
         var8 = var7.subList(Math.max(0, var7.size() - var1), var7.size());
      }

      return var8;
   }

   private void holes(StringBuilder var1, DiagMoney var2) {
      var1.append("===== 10.1 откуда берутся и куда уходят деньги =====\n");
      var2.write(var1);
      if (this.holes == null) {
         var1.append("\nХранилища не прочитаны: поток сервера не отвечал.\n");
      } else {
         part(var1, "10.2 балансы", () -> this.holes.money(var1, this.bad));
         part(var1, "10.3 выписки банка", () -> this.holes.statements(var1, this.bad));
         part(var1, "10.4 журнал действий", () -> this.holes.journal(var1, this.bad));
         part(var1, "10.5 журнал подозрений античита", () -> this.holes.suspicion(var1));
         part(var1, "10.6 техника в ангарах", () -> this.holes.hangars(var1, this.bad));
         if (this.deep) {
            part(var1, "10.7 вещи игроков", () -> this.holes.items(var1, this.bad));
         } else {
            var1.append("\n===== 10.7 вещи игроков: только в отчёте по команде /fp diag =====\n");
         }

         part(var1, "10.8 команды операторов, которые что-то дают", () -> {
            if (FLPVDiag.commands != null) {
               FLPVDiag.commands.write(var1, 7, 500);
            }
         });
      }
   }

   private static void part(StringBuilder var0, String var1, Runnable var2) {
      var0.append("\n===== ").append(var1).append(" =====\n");

      try {
         var2.run();
      } catch (Throwable var4) {
         var0.append("\nНЕ ДОПИСАНО: ").append(var4).append('\n');
         DiagFaults.note(var1, var4);
      }
   }

   private List<String> findings(DiagTrail var1, DiagMoney var2, DiagWatch var3) {
      ArrayList var4 = new ArrayList();

      try {
         DiagLoad.Minute[] var5 = FLPVDiag.LOAD.minutes();
         int var6 = 0;
         int var7 = 0;
         int var8 = 0;

         for (DiagLoad.Minute var12 : var5) {
            if (var12.tps < 18.0F) {
               var6++;
            }

            if (var12.avg > 25.0F) {
               var8++;
               if (var12.cpu > 0.0F && var12.cpu < 0.75F) {
                  var7++;
               }
            }
         }

         if (var6 > 0) {
            var4.add("TPS ниже 18: " + var6 + " минут из " + var5.length + " (раздел 2)");
         }

         if (var7 > 5) {
            var4.add(
               "В "
                  + var7
                  + " из "
                  + var8
                  + " загруженных минут поток сервера получал меньше 75% процессора на свой тик: он ждал (диск, чанк, замок) или хост отдавал процессор другим (столбец «цп», раздел 2)"
            );
         }

         if (var3 != null) {
            var4.addAll(prefixed("Подвисание: ", var3.causes(4)));
            long[] var18 = var3.stallTotals();
            if (var18[1] > 5000L) {
               var4.add("Процесс целиком стоял " + var18[0] + " раз, всего " + var18[1] / 1000L + " с (раздел 4: паузы GC или хост)");
            }

            double var20 = var3.all.phase("ОЖИДАНИЕ ЧАНКА");
            if (var20 > 0.02) {
               var4.add(String.format(Locale.ROOT, "Поток сервера ждёт чанки внутри тика: %.1f%% работы (раздел 3, «Кто ждал чанк»)", var20 * 100.0));
            }
         }

         long[] var19 = DiagWatch.gcTotals();
         double var21 = (double)var19[0] / Math.max(1L, ManagementFactory.getRuntimeMXBean().getUptime());
         if (var21 > 0.04) {
            var4.add(String.format(Locale.ROOT, "Сборка мусора занимает %.1f%% времени", var21 * 100.0));
         }

         int var22 = live(var5);
         long var13 = Runtime.getRuntime().maxMemory() >> 20;
         if (var22 > var13 * 0.8) {
            var4.add("Память почти кончилась: после уборки занято " + var22 + " из " + var13 + " МБ");
         }

         for (DiagErrors.Group var16 : FLPVDiag.ERRORS.sorted()) {
            if (var16.n.sum() >= 2000L || var16.level.equals("FATAL")) {
               var4.add("В лог сыплется: " + var16.n.sum() + " раз | " + var16.level + " | " + var16.logger + " | " + cut(var16.text, 160));
               if (var4.size() > 40) {
                  break;
               }
            }
         }

         var4.addAll(prefixed("Клиенты теряются после действия ", var1.suspects(5)));
         if (FLPVDiag.crashes != null) {
            var4.addAll(prefixed("Вылет клиентов за 3 дня: ", FLPVDiag.crashes.top(6, 3)));
         }

         var4.addAll(prefixed("Заработок выбивается: ", var2.outliers(6)));

         for (String var24 : var2.pairs(5, 40)) {
            if (var24.endsWith("ОБА ДРУГ ДРУГА")) {
               var4.add("Набивают друг друга: " + var24);
            }
         }
      } catch (Throwable var17) {
         DiagFaults.note("findings", var17);
      }

      var4.addAll(this.bad);
      return (List<String>)(var4.size() > 120 ? var4.subList(0, 120) : var4);
   }

   private static List<String> prefixed(String var0, List<String> var1) {
      return var1.stream().map(var1x -> var0 + var1x).toList();
   }

   private static String cut(String var0, int var1) {
      return var0.length() > var1 ? var0.substring(0, var1) + "…" : var0;
   }

   private static int live(DiagLoad.Minute[] var0) {
      int var1 = 0;

      for (int var2 = Math.max(0, var0.length - 60); var2 < var0.length; var2++) {
         if (var0[var2].heapLowMb > 0 && (var1 == 0 || var0[var2].heapLowMb < var1)) {
            var1 = var0[var2].heapLowMb;
         }
      }

      return var1;
   }

   private static String f1(double var0) {
      return String.format(Locale.ROOT, "%.1f", var0);
   }

   private void digest(DiagTrail var1, DiagWatch var2, int var3) {
      DiagLoad.Minute[] var4 = FLPVDiag.LOAD.minutes();
      DiagLoad.Minute var5 = null;

      for (DiagLoad.Minute var9 : var4) {
         if (var5 == null || var9.avg > var5.avg) {
            var5 = var9;
         }
      }

      double[] var12 = FLPVDiag.LOAD.now(System.nanoTime());
      this.digest
         .add(
            new DiagReport.Say("load", "Сейчас TPS %s, тик %s мс (95%% быстрее %s, худший %s)", f1(var12[3]), f1(var12[0]), f1(var12[1]), Math.round(var12[2]))
         );
      if (var5 != null) {
         this.digest
            .add(
               new DiagReport.Say(
                  "worst",
                  "Худшая минута %s МСК: TPS %s, тик %s мс, игроков %s",
                  DiagLoad.CLOCK.format(Instant.ofEpochSecond(var5.at * 60L)),
                  f1(var5.tps),
                  f1(var5.avg),
                  var5.players
               )
            );
      }

      if (var2 != null) {
         DiagProfile var13 = this.from != null && var2.lastDense() != null ? var2.lastDense() : var2.all;
         this.digest
            .add(
               new DiagReport.Say(
                  "who", "Поток сервера занят %s времени, больше всех: %s", DiagProfile.pct(var13.busy(), var13.taken()), String.join(", ", var13.topOwners(3))
               )
            );
         List var15 = var2.causes(1);
         this.digest
            .add(
               new DiagReport.Say(
                  "freeze", "Подвисаний дольше 150 мс: %s. Чаще всего: %s", var2.freezes(), var15.isEmpty() ? "-" : cut((String)var15.get(0), 140)
               )
            );
      }

      List var14 = FLPVDiag.ERRORS.sorted();
      this.digest
         .add(
            new DiagReport.Say(
               "errors",
               "Строк WARN и ERROR: %s, видов %s. Чаще всего: %s",
               FLPVDiag.ERRORS.badLines(),
               FLPVDiag.ERRORS.groupCount(),
               var14.isEmpty() ? "-" : cut(((DiagErrors.Group)var14.get(0)).text.replace('\n', ' '), 110)
            )
         );
      int[] var16 = var1.totals();
      List var17 = var1.suspects(1);
      this.digest
         .add(
            new DiagReport.Say(
               "lost",
               "Выходов игроков %s: вернулись сразу %s, таймаут %s, вылет подтверждён %s. Подозрительно: %s",
               var16[0],
               var16[1],
               var16[2],
               var16[3],
               var17.isEmpty() ? "-" : cut((String)var17.get(0), 130)
            )
         );
      Runtime var10 = Runtime.getRuntime();
      long[] var11 = DiagWatch.gcTotals();
      this.digest
         .add(
            new DiagReport.Say(
               "memory",
               "Память: %s из %s ГБ, после уборки %s ГБ, сборка мусора %s времени",
               f1((var10.totalMemory() - var10.freeMemory()) / 1.0737418E9F),
               f1(var10.maxMemory() / 1.0737418E9F),
               f1(live(var4) / 1024.0),
               DiagProfile.pct(var11[0], ManagementFactory.getRuntimeMXBean().getUptime())
            )
         );
      this.digest.add(new DiagReport.Say("found", "Подозрительного в отчёте: %s", var3));
   }

   private interface Body {
      void write(StringBuilder var1) throws Exception;
   }

   record Say(String key, String ru, Object... args) {
      MutableComponent component() {
         return Component.translatableWithFallback("flpv.diag." + this.key, this.ru, this.args);
      }

      String text() {
         return String.format(Locale.ROOT, this.ru, this.args);
      }
   }

   private record Section(String title, String text) {
   }
}
