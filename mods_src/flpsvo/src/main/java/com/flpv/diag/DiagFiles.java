package com.flpv.diag;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.BufferedReader;
import java.io.EOFException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

final class DiagFiles {
   private static final Map<String, Integer> VERSIONS = Map.ofEntries(
      Map.entry("areas.json", 5),
      Map.entry("battle.json", 7),
      Map.entry("command_guard.json", 16),
      Map.entry("convoys.json", 11),
      Map.entry("daily_top.json", 2),
      Map.entry("drone_blasts.json", 8),
      Map.entry("grid.json", 10),
      Map.entry("hangar.json", 5),
      Map.entry("haul.json", 19),
      Map.entry("heli_crash.json", 2),
      Map.entry("housing.json", 4),
      Map.entry("loader.json", 2),
      Map.entry("lumber.json", 6),
      Map.entry("orgs_config.json", 2),
      Map.entry("payday.json", 3),
      Map.entry("perebiv.json", 3),
      Map.entry("research.json", 40),
      Map.entry("supplier_catalog.json", 21),
      Map.entry("trophies.json", 11),
      Map.entry("ugonka.json", 9),
      Map.entry("weed_config.json", 8),
      Map.entry("campaign.json", 3),
      Map.entry("phases.json", 8),
      Map.entry("winter.json", 6)
   );
   private static final Map<String, long[]> SAVES = new ConcurrentHashMap<>();

   private DiagFiles() {
   }

   static void saved(String var0, long var1, int var3) {
      if (SAVES.size() <= 400 || SAVES.containsKey(var0)) {
         long[] var4 = SAVES.computeIfAbsent(var0, var0x -> new long[4]);
         synchronized (var4) {
            var4[0]++;
            var4[1] += var1;
            var4[2] = Math.max(var4[2], var1);
            var4[3] = var3;
         }
      }
   }

   private static DiagFiles.Look look(Path var0) {
      DiagFiles.Look var1 = new DiagFiles.Look();

      try (BufferedReader var2 = Files.newBufferedReader(var0, StandardCharsets.UTF_8)) {
         JsonReader var3 = new JsonReader(var2);

         try {
            var3.setLenient(true);
            if (var3.peek() == JsonToken.BEGIN_OBJECT) {
               var3.beginObject();

               while (var3.hasNext()) {
                  String var4 = var3.nextName();
                  if (var4.equals("version") && var3.peek() == JsonToken.NUMBER) {
                     var1.version = var3.nextString();
                  } else {
                     var3.skipValue();
                  }
               }

               var3.endObject();
            } else {
               var3.skipValue();
            }

            if (var3.peek() != JsonToken.END_DOCUMENT) {
               var1.fault = "после конца данных ещё текст";
            }
         } catch (Throwable var8) {
            try {
               var3.close();
            } catch (Throwable var7) {
               var8.addSuppressed(var7);
            }

            throw var8;
         }

         var3.close();
      } catch (EOFException var10) {
         var1.fault = "файл пустой или обрезан";
      } catch (Exception var11) {
         var1.fault = var11.getClass().getSimpleName() + ": " + DiagClean.clean(var11.getMessage(), 160);
      }

      return var1;
   }

   static void crashes(StringBuilder var0, Path var1, List<String> var2) {
      ArrayList<Path> var3 = new ArrayList<>();

      for (Path var7 : new Path[]{var1.resolve("crash-reports"), var1}) {
         if (Files.isDirectory(var7)) {
            try (Stream<Path> var8 = Files.list(var7)) {
               var8.filter(var0x -> var0x.getFileName().toString().matches("crash-.*\\.txt|hs_err_pid\\d+\\.log")).forEach(var3::add);
            } catch (Exception var18) {
               var0.append("Папка не читается: ").append(var7.getFileName()).append(' ').append(var18.getClass().getSimpleName()).append('\n');
            }
         }
      }

      var0.append("-- Падения самого сервера: отчётов ").append(var3.size()).append(", последние восемь\n");
      var3.sort(Comparator.<Path, Long>comparing(var0x -> var0x.toFile().lastModified()).reversed());
      long var19 = System.currentTimeMillis();

      for (Path var21 : var3.subList(0, Math.min(8, var3.size()))) {
         String var22 = var21.getFileName().toString();

         try (InputStream var9 = Files.newInputStream(var21)) {
            List var10 = new String(var9.readNBytes(600000), StandardCharsets.UTF_8).lines().toList();
            DiagClean.Digest var11 = DiagClean.checked(var22.startsWith("hs_err") ? DiagClean.jvm(var10) : DiagClean.game(var10));
            String var12 = DiagWatch.STAMP.format(Instant.ofEpochMilli(var21.toFile().lastModified()))
               + " | "
               + var22
               + " | "
               + var11.title
               + " | "
               + var11.error;
            var0.append("\n# ").append(var12).append('\n').append(var11.stack).append('\n');
            if (var19 - var21.toFile().lastModified() < 259200000L) {
               var2.add("Сервер падал: " + var12);
            }
         } catch (Exception var16) {
            var0.append("\n# ").append(var22).append(": не прочитан, ").append(var16.getClass().getSimpleName()).append('\n');
         }
      }

      var0.append('\n');
   }

   static void write(StringBuilder var0, List<Path> var1, List<String> var2) {
      for (Path var4 : var1) {
         if (Files.isDirectory(var4)) {
            folder(var0, var4, var2);
         }
      }

      var0.append(
         "\n-- Сохранения хранилищ: сколько раз, всего мс и худший раз на потоке, который сохранял (превращение в текст; на диск пишет другой поток), размер\n"
      );
      SAVES.entrySet()
         .stream()
         .sorted((var0x, var1x) -> Long.compare(var1x.getValue()[1], var0x.getValue()[1]))
         .limit(60L)
         .forEach(
            var2x -> {
               long[] var3 = var2x.getValue();
               var0.append(
                  String.format(
                     Locale.ROOT,
                     "%6d раз %9.1f мс, худший %7.1f мс, %9d знаков  %s\n",
                     var3[0],
                     var3[1] / 1000000.0,
                     var3[2] / 1000000.0,
                     var3[3],
                     var2x.getKey()
                  )
               );
               if (var3[2] > 50000000L) {
                  var2.add(String.format(Locale.ROOT, "Сохранение %s держит поток до %.0f мс (%d раз)", var2x.getKey(), var3[2] / 1000000.0, var3[0]));
               }
            }
         );
   }

   private static void folder(StringBuilder var0, Path var1, List<String> var2) {
      ArrayList<Path> var3 = new ArrayList<>();

      try (Stream<Path> var4 = Files.list(var1)) {
         var4.filter(var0x -> Files.isRegularFile(var0x)).sorted().limit(600L).forEach(var3::add);
      } catch (Exception var22) {
         var0.append("Папка не читается: ").append(var22.getClass().getSimpleName()).append('\n');
         return;
      }

      long var23 = System.currentTimeMillis();
      long var6 = 0L;
      StringBuilder var8 = new StringBuilder();

      for (Path var10 : var3) {
         String var11 = var10.getFileName().toString();

         try {
            long var12 = Files.size(var10);
            long var14 = var23 - Files.getLastModifiedTime(var10).toMillis();
            var6 += var12;
            if (var11.contains(".corrupt-")) {
               var2.add("Файл " + var11 + ": не прочитался при запуске и отложен, хранилище начало с нуля");
               var0.append("ПОВРЕЖДЁН и отложен: ").append(var11).append(", ").append(var12).append(" байт\n");
            } else if (!var11.endsWith(".json")) {
               var8.append(String.format(Locale.ROOT, "%10d  %6d ч  %s\n", var12, var14 / 3600000L, var11));
            } else {
               DiagFiles.Look var16 = var12 > 41943040L ? new DiagFiles.Look() : look(var10);
               Integer var17 = VERSIONS.get(var11);
               boolean var18 = var17 != null && !var16.version.isEmpty() && Double.parseDouble(var16.version) < var17.intValue();
               if (var16.fault != null) {
                  var2.add("Файл " + var11 + " не разбирается: " + var16.fault);
               }

               if (var18) {
                  var2.add("Файл " + var11 + ": старая версия " + var16.version + ", код ждёт от " + var17);
               }

               var8.append(
                  String.format(
                     Locale.ROOT,
                     "%10d  %6d ч  %s%s%s%s\n",
                     var12,
                     var14 / 3600000L,
                     var11,
                     var16.version.isEmpty() ? "" : "  версия " + var16.version,
                     var18 ? "  СТАРАЯ, код ждёт от " + var17 : "",
                     var16.fault == null ? "" : "  НЕ РАЗБИРАЕТСЯ: " + var16.fault
                  )
               );
            }
         } catch (Exception var21) {
            var8.append(var11).append(": ").append(var21.getClass().getSimpleName()).append('\n');
         }
      }

      var0.append("\n-- Папка config/")
         .append(var1.getFileName())
         .append(": файлов ")
         .append(var3.size())
         .append(", всего ")
         .append(DiagCrashes.size(var6))
         .append(". Байт, сколько часов не менялся, имя\n")
         .append((CharSequence)var8);
   }

   private static final class Look {
      String fault;
      String version = "";
   }
}
