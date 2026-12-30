package com.flpv.diag;

import com.google.gson.Gson;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.Map.Entry;

final class DiagCrashes {
   static final int PER_JOIN = 5;
   static final int PER_DAY = 25;
   static final int FAULTS_PER_JOIN = 20;
   static final int KEEP = 3000;
   private static final long MAX_BYTES = 12582912L;
   private static final Gson GSON = new Gson();
   private final List<DiagCrashes.Line> lines = new ArrayList<>();
   private final Map<UUID, int[]> joins = new HashMap<>();
   private final Map<UUID, int[]> faults = new HashMap<>();
   private final Map<UUID, long[]> days = new HashMap<>();
   private final Path file;
   private volatile int refused;
   private final Object limits = new Object();

   DiagCrashes(Path var1) {
      this.file = var1;
   }

   synchronized void load() {
      if (Files.exists(this.file)) {
         try {
            List var1 = Files.readAllLines(this.file, StandardCharsets.UTF_8);

            for (int var2 = Math.max(0, var1.size() - 3000); var2 < var1.size(); var2++) {
               try {
                  DiagCrashes.Line var3 = (DiagCrashes.Line)GSON.fromJson((String)var1.get(var2), DiagCrashes.Line.class);
                  if (var3 != null && var3.d != null) {
                     this.lines.add(var3);
                  }
               } catch (Exception var5) {
               }
            }

            if (Files.size(this.file) > 12582912L || var1.size() > 6000) {
               StringBuilder var7 = new StringBuilder();

               for (DiagCrashes.Line var4 : this.lines) {
                  var7.append(GSON.toJson(var4)).append('\n');
               }

               Path var9 = this.file.resolveSibling(this.file.getFileName() + ".tmp");
               Files.writeString(var9, var7, StandardCharsets.UTF_8);
               Files.move(var9, this.file, StandardCopyOption.REPLACE_EXISTING);
            }
         } catch (Exception var6) {
            DiagFaults.note("client_crashes.jsonl", var6);
         }
      }
   }

   void joined(UUID var1) {
      synchronized (this.limits) {
         this.joins.remove(var1);
         this.faults.remove(var1);
      }
   }

   void left(UUID var1) {
      synchronized (this.limits) {
         this.joins.remove(var1);
         this.faults.remove(var1);
         if (this.days.size() > 2000) {
            this.days.clear();
         }
      }
   }

   boolean room(UUID var1, boolean var2) {
      synchronized (this.limits) {
         long var4 = System.currentTimeMillis() / 86400000L;
         long[] var6 = this.days.computeIfAbsent(var1, var0 -> new long[2]);
         if (var6[0] != var4) {
            var6[0] = var4;
            var6[1] = 0L;
         }

         int[] var7 = (var2 ? this.faults : this.joins).computeIfAbsent(var1, var0 -> new int[1]);
         if (var7[0] < (var2 ? 20 : 5) && var6[1] < 50L) {
            var7[0]++;
            var6[1]++;
            return true;
         } else {
            this.refused++;
            return false;
         }
      }
   }

   synchronized DiagCrashes.Line add(String var1, String var2, DiagClean.Digest var3, String var4) {
      DiagCrashes.Line var5 = new DiagCrashes.Line();
      var5.d = DiagClean.checked(var3);
      var5.at = System.currentTimeMillis() - var5.d.ago * 1000L;
      var5.who = var1;
      var5.mod = DiagClean.clean(var2, 80);
      var5.trail = var4;
      this.lines.add(var5);

      while (this.lines.size() > 3000) {
         this.lines.remove(0);
      }

      return var5;
   }

   void append(DiagCrashes.Line var1) {
      try {
         Files.createDirectories(this.file.getParent());
         Files.writeString(this.file, GSON.toJson(var1) + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
      } catch (Exception var3) {
         DiagFaults.note("client_crashes.jsonl", var3);
      }
   }

   private synchronized List<Entry<String, DiagCrashes.Group>> groups(long var1) {
      HashMap<String, DiagCrashes.Group> var3 = new HashMap<>();

      for (DiagCrashes.Line var5 : this.lines) {
         if (var5.at >= var1) {
            DiagCrashes.Group var6 = var3.computeIfAbsent(
               var5.d.kind + " | " + DiagClean.key(var5.d.error.isEmpty() ? var5.d.title : var5.d.error, var5.d.stack), var0 -> new DiagCrashes.Group()
            );
            var6.n++;
            var6.first = Math.min(var6.first, var5.at);
            var6.last = Math.max(var6.last, var5.at);
            var6.who.add(var5.who);
            if (!var5.d.screen.isEmpty()) {
               var6.screens.merge(var5.d.screen, 1, Integer::sum);
            }

            if (!var5.d.gpu.isEmpty()) {
               var6.gpus.merge(var5.d.gpu.split(";")[0].trim(), 1, Integer::sum);
            }

            if (!var5.mod.isEmpty()) {
               var6.mods.merge(var5.mod, 1, Integer::sum);
            }

            if (!var5.trail.isEmpty() && var6.trails.size() < 6) {
               var6.trails.add(var5.who + ": " + var5.trail);
            }

            var6.sample = var5;
         }
      }

      ArrayList<Entry<String, DiagCrashes.Group>> var7 = new ArrayList<>(var3.entrySet());
      var7.sort((var0, var1x) -> ((DiagCrashes.Group)var1x.getValue()).n - ((DiagCrashes.Group)var0.getValue()).n);
      return var7;
   }

   List<String> top(int var1, int var2) {
      ArrayList var3 = new ArrayList();

      for (Entry var5 : this.groups(System.currentTimeMillis() - var2 * 86400000L)) {
         if (var3.size() >= var1) {
            break;
         }

         var3.add(
            ((DiagCrashes.Group)var5.getValue()).n
               + " раз у "
               + ((DiagCrashes.Group)var5.getValue()).who.size()
               + " игр.: "
               + (String)var5.getKey()
               + (
                  ((DiagCrashes.Group)var5.getValue()).screens.isEmpty()
                     ? ""
                     : " | экран " + ((DiagCrashes.Group)var5.getValue()).screens.keySet().iterator().next()
               )
         );
      }

      return var3;
   }

   synchronized int count(int var1) {
      long var2 = System.currentTimeMillis() - var1 * 86400000L;
      int var4 = 0;

      for (DiagCrashes.Line var6 : this.lines) {
         if (var6.at >= var2 && !var6.d.kind.equals("fault")) {
            var4++;
         }
      }

      return var4;
   }

   void write(StringBuilder var1) {
      var1.append(
            "Присылают клиенты с раунда 243 после входа: отчёты игры (crash), падения самой Java или драйвера (jvm), сбои, пойманные нашими окнами (fault), и «игра исчезла без отчёта» (gone: убита, зависла, выключили ПК). Записей "
         )
         .append(this.lines.size())
         .append(", отказано по лимиту ")
         .append(this.refused)
         .append(".\n");
      int var2 = 0;

      for (Entry var4 : this.groups(0L)) {
         DiagCrashes.Group var5 = (DiagCrashes.Group)var4.getValue();
         if (++var2 > 80) {
            break;
         }

         var1.append("\n# ")
            .append(var5.n)
            .append(" раз у ")
            .append(var5.who.size())
            .append(" игроков | ")
            .append(DiagWatch.STAMP.format(Instant.ofEpochMilli(var5.first)))
            .append(" - ")
            .append(DiagWatch.STAMP.format(Instant.ofEpochMilli(var5.last)))
            .append(" | ")
            .append((String)var4.getKey())
            .append('\n');
         var1.append("  кто: ").append(cut(String.join(", ", var5.who), 400)).append('\n');
         if (!var5.screens.isEmpty()) {
            var1.append("  экран: ").append(cut(var5.screens.toString(), 400)).append('\n');
         }

         if (!var5.gpus.isEmpty()) {
            var1.append("  видеокарты: ").append(cut(var5.gpus.toString(), 400)).append('\n');
         }

         if (!var5.mods.isEmpty()) {
            var1.append("  сборки: ").append(cut(var5.mods.toString(), 300)).append('\n');
         }

         for (String var7 : var5.trails) {
            var1.append("  перед этим на сервере: ").append(cut(var7, 500)).append('\n');
         }

         var1.append("  ").append(var5.sample.d.title).append(" | ").append(var5.sample.d.error).append(" | ").append(var5.sample.d.info).append('\n');
         int var11 = 0;

         for (String var10 : var5.sample.d.stack.split("\n")) {
            if (var11++ < (var2 <= 25 ? 60 : 15)) {
               var1.append("    ").append(var10).append('\n');
            }
         }
      }
   }

   private static String cut(String var0, int var1) {
      return var0.length() > var1 ? var0.substring(0, var1) + "…" : var0;
   }

   static String size(long var0) {
      return String.format(Locale.ROOT, "%.1f МБ", var0 / 1048576.0);
   }

   private static final class Group {
      int n;
      long first = Long.MAX_VALUE;
      long last;
      final TreeSet<String> who = new TreeSet<>();
      final Map<String, Integer> screens = new TreeMap<>();
      final Map<String, Integer> gpus = new TreeMap<>();
      final Map<String, Integer> mods = new TreeMap<>();
      final List<String> trails = new ArrayList<>();
      DiagCrashes.Line sample;
   }

   static final class Line {
      long at;
      String who = "";
      String mod = "";
      String trail = "";
      DiagClean.Digest d;
   }
}
