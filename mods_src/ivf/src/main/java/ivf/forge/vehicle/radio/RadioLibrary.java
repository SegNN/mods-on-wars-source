package ivf.forge.vehicle.radio;

import com.mojang.logging.LogUtils;
import ivf.forge.IvfServerConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

public final class RadioLibrary {
   private static final Logger LOG = LogUtils.getLogger();
   public static final long MEMORY = 134217728L;
   public static final long MAX_FILE = 67108864L;
   public static final int MAX_STATIONS = 12;
   public static final int MAX_NAME = 24;
   private static final ExecutorService FILES = executor("IVF radio files", 64);
   private static final ExecutorService TUBE = executor("IVF radio YouTube", 16);
   private static volatile Map<String, RadioLibrary.Station> stations = Map.of();
   private static volatile boolean youtube;
   private static final LinkedHashMap<Path, OggTrack> TRACKS = new LinkedHashMap<>(16, 0.75F, true);
   private static final Set<Path> LOADING = ConcurrentHashMap.newKeySet();
   private static final Map<String, List<Consumer<YoutubeFetch.Result>>> JOBS = new HashMap<>();
   private static long memory;

   private RadioLibrary() {
   }

   private static ExecutorService executor(String name, int queue) {
      return new ThreadPoolExecutor(1, 1, 30L, TimeUnit.SECONDS, new ArrayBlockingQueue<>(queue), r -> {
         Thread t = new Thread(r, name);
         t.setDaemon(true);
         t.setPriority(4);
         return t;
      });
   }

   public static Path folder() {
      return FMLPaths.CONFIGDIR.get().resolve("ivf").resolve("radio");
   }

   public static Path cache() {
      return FMLPaths.CONFIGDIR.get().resolve("ivf").resolve("radio_cache");
   }

   public static RadioLibrary.Station station(String name) {
      return stations.get(name);
   }

   public static List<String> stationNames() {
      return new ArrayList<>(stations.keySet());
   }

   public static boolean youtubeAvailable() {
      return youtube && IvfServerConfig.radioYoutube();
   }

   static YoutubeFetch.Settings settings() {
      return new YoutubeFetch.Settings(
         IvfServerConfig.radioYtDlp(),
         IvfServerConfig.radioFfmpeg(),
         cache(),
         IvfServerConfig.radioYoutubeMinutes() * 60,
         IvfServerConfig.radioYoutubeKbps(),
         IvfServerConfig.radioCacheMegabytes() * 1048576L,
         IvfServerConfig.radioYoutubeTimeout()
      );
   }

   public static void reload(MinecraftServer server, Consumer<String> done) {
      YoutubeFetch.Settings settings = settings();
      boolean wantTube = IvfServerConfig.radioYoutube();

      try {
         FILES.execute(
            () -> {
               LinkedHashMap<String, RadioLibrary.Station> found = new LinkedHashMap<>();
               int files = 0;
               int bad = 0;
               long epoch = System.currentTimeMillis();

               try {
                  Files.createDirectories(folder());

                  List<Path> dirs;
                  try (Stream<Path> list = Files.list(folder())) {
                     dirs = list.filter(x$0 -> Files.isDirectory(x$0)).sorted().toList();
                  }

                  for (Path dir : dirs) {
                     if (found.size() >= 12) {
                        break;
                     }

                     String name = dir.getFileName().toString().trim();
                     if (!name.isEmpty() && !name.startsWith(".")) {
                        if (name.length() > 24) {
                           name = name.substring(0, 24);
                        }

                        List<Path> oggs;
                        try (Stream<Path> list = Files.list(dir)) {
                           oggs = list.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".ogg") && Files.isRegularFile(p))
                              .sorted()
                              .toList();
                        }

                        ArrayList<RadioTimeline.Entry> entries = new ArrayList<>();

                        for (Path ogg : oggs) {
                           try {
                              OggTrack t = OggTrack.read(ogg, 67108864L);
                              entries.add(new RadioTimeline.Entry(ogg, t.durationMs, ogg.getFileName().toString()));
                              files++;
                           } catch (RuntimeException | IOException var22) {
                              bad++;
                              LOG.warn("IVF radio: skipped {} ({})", ogg, var22.getMessage());
                           }
                        }

                        if (!entries.isEmpty()) {
                           if (Files.exists(dir.resolve("shuffle"))) {
                              Collections.shuffle(entries, new Random(epoch));
                           }

                           found.put(name, new RadioLibrary.Station(name, RadioTimeline.playlist(List.copyOf(entries), epoch), entries.size()));
                        }
                     }
                  }
               } catch (IOException var25) {
                  LOG.warn("IVF radio: cannot read {}", folder(), var25);
               }

               boolean tube = wantTube && YoutubeFetch.available(settings);
               if (wantTube && !tube) {
                  LOG.warn("IVF radio: YouTube off, yt-dlp ({}) or ffmpeg ({}) does not run", settings.ytDlp(), settings.ffmpeg());
               }

               String report = found.size()
                  + " stations, "
                  + files
                  + " files"
                  + (bad > 0 ? ", " + bad + " skipped" : "")
                  + ", YouTube "
                  + (tube ? "on" : "off");
               synchronized (RadioLibrary.class) {
                  TRACKS.clear();
                  memory = 0L;
               }

               server.execute(() -> {
                  stations = found;
                  youtube = tube;
                  done.accept(report);
               });
            }
         );
      } catch (RejectedExecutionException var5) {
         done.accept("busy");
      }
   }

   public static OggTrack track(Path file) {
      synchronized (RadioLibrary.class) {
         OggTrack t = TRACKS.get(file);
         if (t != null) {
            return t;
         }
      }

      if (LOADING.add(file)) {
         try {
            FILES.execute(() -> {
               try {
                  OggTrack tx = OggTrack.read(file, 67108864L);
                  synchronized (RadioLibrary.class) {
                     TRACKS.put(file, tx);
                     memory = memory + tx.data.length;
                     Iterator<Entry<Path, OggTrack>> it = TRACKS.entrySet().iterator();

                     while (memory > 134217728L && it.hasNext()) {
                        Entry<Path, OggTrack> e = it.next();
                        if (!e.getKey().equals(file)) {
                           memory = memory - e.getValue().data.length;
                           it.remove();
                        }
                     }
                  }
               } catch (RuntimeException | IOException var11) {
                  LOG.warn("IVF radio: cannot read {} ({})", file, var11.getMessage());
               } finally {
                  LOADING.remove(file);
               }
            });
         } catch (RejectedExecutionException var4) {
            LOADING.remove(file);
         }
      }

      return null;
   }

   public static void youtube(MinecraftServer server, String id, Consumer<YoutubeFetch.Result> done) {
      if (!youtubeAvailable()) {
         done.accept(new YoutubeFetch.Result(null, null, 0L, "radio.ivf.error.youtube_off"));
      } else {
         List<Consumer<YoutubeFetch.Result>> waiting = JOBS.get(id);
         if (waiting != null) {
            waiting.add(done);
         } else {
            ArrayList<Consumer<YoutubeFetch.Result>> list = new ArrayList<>();
            list.add(done);
            JOBS.put(id, list);
            YoutubeFetch.Settings settings = settings();

            try {
               TUBE.execute(() -> {
                  YoutubeFetch.Result result;
                  try {
                     result = YoutubeFetch.fetch(settings, id);
                  } catch (YoutubeFetch.Failure var5x) {
                     result = new YoutubeFetch.Result(null, null, 0L, var5x.getMessage());
                  } catch (InterruptedException var6) {
                     result = new YoutubeFetch.Result(null, null, 0L, "radio.ivf.error.youtube_convert");
                  } catch (RuntimeException var7x) {
                     LOG.warn("IVF radio: YouTube {} failed", id, var7x);
                     result = new YoutubeFetch.Result(null, null, 0L, "radio.ivf.error.youtube_convert");
                  }

                  YoutubeFetch.Result r = result;
                  server.execute(() -> {
                     List<Consumer<YoutubeFetch.Result>> all = JOBS.remove(id);
                     if (all != null) {
                        for (Consumer<YoutubeFetch.Result> c : all) {
                           c.accept(r);
                        }
                     }
                  });
               });
            } catch (RejectedExecutionException var7) {
               JOBS.remove(id);
               done.accept(new YoutubeFetch.Result(null, null, 0L, "radio.ivf.error.youtube_busy"));
            }
         }
      }
   }

   public record Station(String name, RadioTimeline timeline, int tracks) {
   }
}
