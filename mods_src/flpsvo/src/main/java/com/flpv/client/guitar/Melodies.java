package com.flpv.client.guitar;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

public final class Melodies {
   private static final int MOST = 200;
   private static final int MIDI_MAX = 4194304;
   private static final int SOUND_MAX = 20971520;
   private static final int WAV_MAX = 67108864;
   private static final ExecutorService WORK = Executors.newSingleThreadExecutor(var0 -> {
      Thread var1 = new Thread(var0, "FrontPole-Guitar");
      var1.setDaemon(true);
      var1.setPriority(1);
      return var1;
   });
   private static final Set<String> FAILED = new HashSet<>();
   private static volatile List<Melodies.Melody> list = List.of();
   private static volatile String word = "";
   private static volatile boolean bad;
   private static volatile float part = -1.0F;

   private Melodies() {
   }

   public static Path dir() {
      return FLPVJson.dir().resolve("guitar");
   }

   public static List<Melodies.Melody> list() {
      return list;
   }

   public static String word() {
      return word;
   }

   public static boolean bad() {
      return bad;
   }

   public static float part() {
      return part;
   }

   private static void say(String var0, boolean var1) {
      word = var0;
      bad = var1;
   }

   private static void work(Runnable var0) {
      WORK.execute(() -> {
         try {
            var0.run();
         } catch (Throwable var5) {
            FLPV.LOGGER.warn("[Guitar] the folder of the melodies", var5);
            say("Не получилось: " + var5.getClass().getSimpleName(), true);
         } finally {
            part = -1.0F;
         }
      });
   }

   public static void refresh() {
      work(() -> {
         scan();

         for (Path var1 : files()) {
            String var2 = ending(var1);
            if (sound(var2) && !Files.exists(dir().resolve(plain(var1) + ".mid")) && !FAILED.contains(var1.toString() + stamp(var1))) {
               if (!take(var1, plain(var1))) {
                  FAILED.add(var1.toString() + stamp(var1));
               }

               scan();
            }
         }
      });
   }

   public static void take(List<Path> var0) {
      List<Path> var1 = List.copyOf(var0);
      work(() -> {
         for (Path var2 : var1) {
            if (Files.isRegularFile(var2)) {
               take(var2, free(plain(var2)));
            }

            scan();
         }
      });
   }

   public static void delete(Melodies.Melody var0) {
      work(() -> {
         try {
            Files.deleteIfExists(var0.file());

            for (Path var2 : files()) {
               if (sound(ending(var2)) && plain(var2).equals(var0.name())) {
                  Files.deleteIfExists(var2);
               }
            }

            say("«" + var0.name() + "» удалена", false);
         } catch (IOException var3) {
            say("Файл не удаляется: он открыт в другой программе", true);
         }

         scan();
      });
   }

   private static boolean take(Path var0, String var1) {
      String var2 = ending(var0);

      boolean var4;
      try {
         boolean var3 = var2.equals("mid") || var2.equals("midi");
         if (!var3 && !sound(var2)) {
            throw new IOException("нужен mid, mp3, ogg или wav");
         }

         long var13 = Files.size(var0);
         if (var13 > (var3 ? 4194304 : (var2.equals("wav") ? 67108864 : 20971520))) {
            throw new IOException("файл больше " + (var3 ? 4 : (var2.equals("wav") ? 64 : 20)) + " МБ");
         }

         if (list.size() >= 200) {
            throw new IOException("мелодий уже 200, удалите лишние");
         }

         Files.createDirectories(dir());
         Tune var6;
         if (var3) {
            var6 = Midi.read(Files.readAllBytes(var0));
         } else {
            part = 0.0F;
            say("Слушаю «" + var1 + "»", false);
            var6 = GuitarEar.listen(Recording.read(Files.readAllBytes(var0), var2), var0x -> part = (float)var0x);
         }

         if (var6.size() == 0) {
            throw new IOException("нот не слышно");
         }

         Files.write(dir().resolve(var1 + ".mid"), Midi.write(var6, var1));
         say("«" + var1 + "» готова: нот " + var6.size(), false);
         return true;
      } catch (IOException var11) {
         say("«" + var1 + "»: " + (var11.getClass() == IOException.class ? var11.getMessage() : "файл не читается"), true);
         var4 = false;
      } finally {
         part = -1.0F;
      }

      return var4;
   }

   private static void scan() {
      ArrayList<Melodies.Melody> var0 = new ArrayList<>();
      Iterator<Path> var1 = files().iterator();

      while (true) {
         Melodies.Melody var6;
         while (true) {
            if (!var1.hasNext()) {
               var0.sort((var0x, var1x) -> var0x.name().compareToIgnoreCase(var1x.name()));
               list = List.copyOf(var0);
               return;
            }

            Path var2 = (Path)var1.next();
            String var3 = ending(var2);
            if ((var3.equals("mid") || var3.equals("midi")) && var0.size() < 200) {
               long var4 = stamp(var2);
               var6 = null;

               for (Melodies.Melody var8 : list) {
                  if (var8.file().equals(var2) && var8.stamp() == var4) {
                     var6 = var8;
                  }
               }

               if (var6 != null) {
                  break;
               }

               try {
                  if (Files.size(var2) <= 4194304L) {
                     var6 = new Melodies.Melody(plain(var2), var2, var4, Midi.read(Files.readAllBytes(var2)));
                     break;
                  }
               } catch (IOException var9) {
                  FLPV.LOGGER.info("[Guitar] a melody is not read: {}", var9.getMessage());
               }
            }
         }

         if (var6.tune().size() > 0) {
            var0.add(var6);
         }
      }
   }

   private static List<Path> files() {
      if (!Files.isDirectory(dir())) {
         return List.of();
      } else {
         try {
            List<Path> var1;
            try (Stream<Path> var0 = Files.list(dir())) {
               var1 = var0.filter(var0x -> Files.isRegularFile(var0x)).limit(1000L).toList();
            }

            return var1;
         } catch (IOException var5) {
            return List.of();
         }
      }
   }

   private static long stamp(Path var0) {
      try {
         return Files.getLastModifiedTime(var0).toMillis() * 31L + Files.size(var0);
      } catch (IOException var2) {
         return 0L;
      }
   }

   private static boolean sound(String var0) {
      return var0.equals("mp3") || var0.equals("ogg") || var0.equals("wav");
   }

   private static String ending(Path var0) {
      String var1 = var0.getFileName().toString();
      return var1.substring(var1.lastIndexOf(46) + 1).toLowerCase(Locale.ROOT);
   }

   private static String plain(Path var0) {
      String var1 = var0.getFileName().toString();
      int var2 = var1.lastIndexOf(46);
      var1 = (var2 > 0 ? var1.substring(0, var2) : var1).replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", " ").trim();
      if (var1.length() > 60) {
         var1 = var1.substring(0, 60).trim();
      }

      return var1.isEmpty() ? "Мелодия" : var1;
   }

   private static String free(String var0) {
      String var1 = var0;

      for (int var2 = 2; Files.exists(dir().resolve(var1 + ".mid")) && var2 < 100; var2++) {
         var1 = var0 + " " + var2;
      }

      return var1;
   }

   public record Melody(String name, Path file, long stamp, Tune tune) {
   }
}
