package com.flpv.apps;

import com.flpv.FLPV;
import com.flpv.diag.FLPVDiag;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVJson {
   public static final Gson GSON = new GsonBuilder().serializeSpecialFloatingPointValues().create();
   public static final Gson PRETTY = new GsonBuilder().setPrettyPrinting().serializeSpecialFloatingPointValues().create();
   private static final Set<Path> UNREADABLE = ConcurrentHashMap.newKeySet();
   private static final ExecutorService IO = Executors.newSingleThreadExecutor(var0 -> {
      Thread var1 = new Thread(var0, "flpv-apps-io");
      var1.setDaemon(true);
      return var1;
   });
   private static volatile boolean sync;
   private static final Map<Path, StringBuilder> TAILS = new HashMap<>();

   private FLPVJson() {
   }

   public static Path dir() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv");
   }

   public static <T> T read(Path var0, Class<T> var1) {
      try {
         if (!Files.exists(var0)) {
            return null;
         } else {
            int var2 = 0;

            while (true) {
               try {
                  Object var4;
                  try (BufferedReader var3 = Files.newBufferedReader(var0, StandardCharsets.UTF_8)) {
                     var4 = GSON.fromJson(var3, var1);
                  }

                  return (T)var4;
               } catch (IOException var10) {
                  if (var2 >= 4) {
                     UNREADABLE.add(var0);
                     FLPV.LOGGER.error("Cannot read {} (I/O error): the store starts empty and this file will not be overwritten", var0.getFileName(), var10);
                     return null;
                  }

                  try {
                     Thread.sleep(60L);
                  } catch (InterruptedException var7) {
                     Thread.currentThread().interrupt();
                  }

                  var2++;
               }
            }
         }
      } catch (Exception var11) {
         FLPV.LOGGER.error("Failed to read {}: the file is moved aside and the store starts empty", var0.getFileName(), var11);

         try {
            Files.move(var0, var0.resolveSibling(var0.getFileName() + ".corrupt-" + System.currentTimeMillis()), StandardCopyOption.REPLACE_EXISTING);
         } catch (Exception var6) {
            UNREADABLE.add(var0);
         }

         return null;
      }
   }

   public static void flushForTests() {
      try {
         IO.submit(() -> {}).get(10L, TimeUnit.SECONDS);
      } catch (Exception var1) {
      }
   }

   public static void finishAndGoSync() {
      sync = true;
      IO.shutdown();

      try {
         IO.awaitTermination(15L, TimeUnit.SECONDS);
      } catch (InterruptedException var1) {
         Thread.currentThread().interrupt();
      }
   }

   public static void write(Path var0, Object var1, boolean var2) {
      long var4 = System.nanoTime();

      String var3;
      try {
         var3 = (var2 ? PRETTY : GSON).toJson(var1);
      } catch (Exception var7) {
         FLPV.LOGGER.error("Failed to serialise {}", var0.getFileName(), var7);
         return;
      }

      FLPVDiag.saved(var0, System.nanoTime() - var4, var3.length());
      writeText(var0, var3);
   }

   public static void writeText(Path var0, String var1) {
      later(() -> writeNow(var0, var1));
   }

   public static void later(Runnable var0) {
      if (!sync && !IO.isShutdown()) {
         try {
            IO.execute(var0);
            return;
         } catch (RejectedExecutionException var2) {
         }
      }

      var0.run();
   }

   public static void append(Path var0, String var1) {
      synchronized (TAILS) {
         StringBuilder var3 = TAILS.get(var0);
         if (var3 != null) {
            var3.append(var1).append(System.lineSeparator());
            return;
         }

         TAILS.put(var0, new StringBuilder(var1).append(System.lineSeparator()));
      }

      if (!sync) {
         try {
            IO.execute(() -> appendNow(var0));
            return;
         } catch (RejectedExecutionException var5) {
         }
      }

      appendNow(var0);
   }

   private static void appendNow(Path var0) {
      StringBuilder var1;
      synchronized (TAILS) {
         var1 = TAILS.remove(var0);
      }

      if (var1 != null) {
         try {
            Files.createDirectories(var0.getParent());
            Files.writeString(var0, var1, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
         } catch (Exception var4) {
            FLPV.LOGGER.warn("Failed to append {}: {}", var0.getFileName(), var4.toString());
         }
      }
   }

   private static void writeNow(Path var0, String var1) {
      if (!UNREADABLE.contains(var0)) {
         try {
            Files.createDirectories(var0.getParent());
            Path var2 = var0.resolveSibling(var0.getFileName() + ".tmp");
            Files.writeString(var2, var1, StandardCharsets.UTF_8);

            try {
               Files.move(var2, var0, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException var4) {
               Files.move(var2, var0, StandardCopyOption.REPLACE_EXISTING);
            }
         } catch (Exception var5) {
            FLPV.LOGGER.error("Failed to write {}", var0.getFileName(), var5);
         }
      }
   }
}
