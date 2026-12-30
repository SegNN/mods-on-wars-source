package ivf.forge.aircraft.client;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;

final class FilmVoxyPreload {
   private static Object importer;
   private static Object instance;
   private static Path report;
   private static volatile boolean complete;
   private static volatile int processed;
   private static volatile int total;
   private static long started;
   private static long lastReport;

   private FilmVoxyPreload() {
   }

   static void begin(Path folder, String world) throws Exception {
      report = folder;
      started = System.nanoTime();
      Minecraft mc = Minecraft.getInstance();
      instance = Class.forName("me.cortex.voxy.commonImpl.VoxyCommon").getMethod("getInstance").invoke(null);
      if (instance == null) {
         throw new IllegalStateException("Voxy instance is disabled or unavailable");
      } else {
         Class<?> identifier = Class.forName("me.cortex.voxy.commonImpl.WorldIdentifier");
         Method method = Arrays.stream(identifier.getMethods())
            .filter(m -> m.getName().equals("ofEngine") && m.getParameterCount() == 1)
            .findFirst()
            .orElseThrow();
         Object engine = method.invoke(null, mc.level);
         Object service = instance.getClass().getMethod("getServiceManager").invoke(instance);
         Object limiter = instance.getClass().getField("savingServiceRateLimiter").get(instance);
         Class<?> type = Class.forName("me.cortex.voxy.commonImpl.importers.WorldImporter");
         importer = type.getConstructors()[0].newInstance(engine, mc.level, service, limiter);
         Path region = mc.gameDirectory.toPath().resolve("saves").resolve(world).resolve("region");
         if (!Files.isDirectory(region)) {
            throw new IllegalStateException("Region folder missing: " + region);
         } else {
            type.getMethod("importRegionDirectoryAsync", File.class).invoke(importer, region.toFile());
            Class<?> update = Class.forName("me.cortex.voxy.commonImpl.importers.IDataImporter$IUpdateCallback");
            Class<?> completion = Class.forName("me.cortex.voxy.commonImpl.importers.IDataImporter$ICompletionCallback");
            Object up = Proxy.newProxyInstance(update.getClassLoader(), new Class[]{update}, (p, m, a) -> {
               if (m.getName().equals("onUpdate")) {
                  processed = (Integer)a[0];
                  total = (Integer)a[1];
               }

               return null;
            });
            Object end = Proxy.newProxyInstance(completion.getClassLoader(), new Class[]{completion}, (p, m, a) -> {
               if (m.getName().equals("onCompletion")) {
                  processed = (Integer)a[0];
                  complete = true;
               }

               return null;
            });
            type.getMethod("runImport", update, completion).invoke(importer, up, end);
            save("IMPORTING all saved region files from " + region);
         }
      }
   }

   private static int atomic(String name) throws Exception {
      Field f = importer.getClass().getDeclaredField(name);
      f.setAccessible(true);
      return ((AtomicInteger)f.get(importer)).get();
   }

   static boolean ready() throws Exception {
      if (importer == null) {
         return false;
      } else {
         processed = atomic("chunksProcessed");
         total = atomic("totalChunks");
         boolean finished = complete && processed == total;
         if (System.nanoTime() - lastReport > 1000000000L) {
            lastReport = System.nanoTime();
            save((finished ? "IMPORTED" : "IMPORTING") + " chunks=" + processed + " total=" + total);
         }

         if (finished) {
            if (processed <= 0) {
               throw new IllegalStateException("Voxy imported no chunks");
            } else {
               save("PASS: every saved region imported; chunks=" + processed + " total=" + total);
               return true;
            }
         } else {
            return false;
         }
      }
   }

   static void save(String message) throws IOException {
      String line = message + " elapsed=" + String.format(Locale.ROOT, "%.1f", (System.nanoTime() - started) * 1.0E-9) + "s\n";
      Files.writeString(report.resolve("voxy-preload.txt"), line);
      System.out.print("IVF FILM VOXY " + line);
   }
}
