package ivf.forge.vehicle.radio;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ProcessBuilder.Redirect;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class YoutubeFetch {
   private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{11}");
   private static final Set<String> HOSTS = Set.of("youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com", "youtu.be", "www.youtu.be");

   private YoutubeFetch() {
   }

   public static boolean isYoutube(String url) {
      try {
         String h = new URI(url.trim()).getHost();
         return h != null && HOSTS.contains(h.toLowerCase(Locale.ROOT));
      } catch (Exception var2) {
         return false;
      }
   }

   public static String videoId(String url) {
      URI u;
      try {
         u = new URI(url.trim());
      } catch (Exception var11) {
         return null;
      }

      String scheme = u.getScheme() == null ? "" : u.getScheme().toLowerCase(Locale.ROOT);
      String host = u.getHost() == null ? "" : u.getHost().toLowerCase(Locale.ROOT);
      String path = u.getPath() == null ? "" : u.getPath();
      if ((scheme.equals("https") || scheme.equals("http")) && HOSTS.contains(host) && u.getUserInfo() == null && u.getPort() == -1) {
         String id = null;
         if (host.endsWith("youtu.be")) {
            id = path.length() > 1 ? path.substring(1) : null;
         } else if (path.equals("/watch")) {
            String q = u.getRawQuery() == null ? "" : u.getRawQuery();

            for (String part : q.split("&")) {
               if (part.startsWith("v=")) {
                  id = part.substring(2);
                  break;
               }
            }
         } else {
            for (String prefix : List.of("/shorts/", "/embed/", "/live/")) {
               if (path.startsWith(prefix)) {
                  id = path.substring(prefix.length());
                  break;
               }
            }
         }

         if (id != null && id.endsWith("/")) {
            id = id.substring(0, id.length() - 1);
         }

         return id != null && ID.matcher(id).matches() ? id : null;
      } else {
         return null;
      }
   }

   public static String canonical(String id) {
      return "https://www.youtube.com/watch?v=" + id;
   }

   public static boolean available(YoutubeFetch.Settings s) {
      try {
         return run(List.of(s.ytDlp(), "--version"), 20).code() == 0 && run(List.of(s.ffmpeg(), "-version"), 20).code() == 0;
      } catch (InterruptedException | IOException var2) {
         return false;
      }
   }

   public static YoutubeFetch.Result fetch(YoutubeFetch.Settings s, String id) throws YoutubeFetch.Failure, InterruptedException {
      if (!ID.matcher(id).matches()) {
         throw new YoutubeFetch.Failure("radio.ivf.error.youtube_url");
      } else {
         Path ogg = s.cache().resolve(id + ".ogg");
         Path meta = s.cache().resolve(id + ".txt");

         try {
            Files.createDirectories(s.cache());
            if (Files.isRegularFile(ogg)) {
               ogg.toFile().setLastModified(System.currentTimeMillis());
               return new YoutubeFetch.Result(ogg, readTitle(meta), OggTrack.read(ogg, 268435456L).durationMs, null);
            } else {
               String url = canonical(id);
               YoutubeFetch.Run info = run(
                  List.of(
                     s.ytDlp(),
                     "--ignore-config",
                     "--no-playlist",
                     "--no-warnings",
                     "--skip-download",
                     "--print",
                     "%(is_live)s|%(duration)s|%(title)s",
                     "--",
                     url
                  ),
                  60
               );
               if (info.code() != 0) {
                  throw new YoutubeFetch.Failure("radio.ivf.error.youtube_unavailable");
               } else {
                  String line = info.output().lines().filter(l -> l.contains("|")).reduce((a, b) -> b).orElse("");
                  String[] f = line.split("\\|", 3);
                  if (f.length < 3) {
                     throw new YoutubeFetch.Failure("radio.ivf.error.youtube_unavailable");
                  } else if (f[0].trim().equalsIgnoreCase("true")) {
                     throw new YoutubeFetch.Failure("radio.ivf.error.youtube_live");
                  } else {
                     double seconds;
                     try {
                        seconds = Double.parseDouble(f[1].trim());
                     } catch (NumberFormatException var26) {
                        throw new YoutubeFetch.Failure("radio.ivf.error.youtube_live");
                     }

                     if (seconds > s.maxSeconds()) {
                        throw new YoutubeFetch.Failure("radio.ivf.error.youtube_long");
                     } else {
                        String title = f[2].trim();
                        if (title.length() > 120) {
                           title = title.substring(0, 120);
                        }

                        Path work = Files.createTempDirectory(s.cache(), "job-");

                        long duration;
                        try {
                           YoutubeFetch.Run got = run(
                              List.of(
                                 s.ytDlp(),
                                 "--ignore-config",
                                 "--no-playlist",
                                 "--no-warnings",
                                 "--no-progress",
                                 "--no-part",
                                 "--no-mtime",
                                 "-f",
                                 "bestaudio/best",
                                 "--max-filesize",
                                 "300M",
                                 "-o",
                                 work.resolve("src.%(ext)s").toString(),
                                 "--",
                                 url
                              ),
                              s.timeoutSeconds()
                           );

                           Path src;
                           try (Stream<Path> list = Files.list(work)) {
                              src = list.filter(p -> p.getFileName().toString().startsWith("src.")).findFirst().orElse(null);
                           }

                           if (got.code() != 0 || src == null) {
                              throw new YoutubeFetch.Failure("radio.ivf.error.youtube_unavailable");
                           }

                           Path out = work.resolve("out.ogg");
                           YoutubeFetch.Run conv = run(
                              List.of(
                                 s.ffmpeg(),
                                 "-hide_banner",
                                 "-nostdin",
                                 "-loglevel",
                                 "error",
                                 "-y",
                                 "-i",
                                 src.toString(),
                                 "-vn",
                                 "-sn",
                                 "-dn",
                                 "-map_metadata",
                                 "-1",
                                 "-t",
                                 Integer.toString(s.maxSeconds()),
                                 "-ac",
                                 "1",
                                 "-ar",
                                 "44100",
                                 "-c:a",
                                 "libvorbis",
                                 "-b:a",
                                 s.kbps() + "k",
                                 "-f",
                                 "ogg",
                                 out.toString()
                              ),
                              s.timeoutSeconds()
                           );
                           if (conv.code() != 0 || !Files.isRegularFile(out)) {
                              throw new YoutubeFetch.Failure("radio.ivf.error.youtube_convert");
                           }

                           duration = OggTrack.read(out, 268435456L).durationMs;
                           Files.writeString(meta, title, StandardCharsets.UTF_8);
                           Files.move(out, ogg, StandardCopyOption.REPLACE_EXISTING);
                        } finally {
                           delete(work);
                        }

                        prune(s.cache(), s.cacheBytes(), ogg);
                        return new YoutubeFetch.Result(ogg, title, duration, null);
                     }
                  }
               }
            }
         } catch (IOException var29) {
            throw new YoutubeFetch.Failure("radio.ivf.error.youtube_convert");
         }
      }
   }

   private static String readTitle(Path meta) {
      try {
         return Files.readString(meta, StandardCharsets.UTF_8).trim();
      } catch (IOException var2) {
         return "";
      }
   }

   static void prune(Path cache, long cap, Path keep) throws IOException {
      List<Path> files;
      try (Stream<Path> list = Files.list(cache)) {
         files = new ArrayList<>(list.filter(p -> p.toString().endsWith(".ogg")).toList());
      }

      long total = 0L;

      for (Path f : files) {
         total += Files.size(f);
      }

      files.sort(Comparator.comparingLong(p -> p.toFile().lastModified()));

      for (Path f : files) {
         if (total <= cap) {
            break;
         }

         if (!f.equals(keep)) {
            total -= Files.size(f);
            Files.deleteIfExists(f);
            String n = f.getFileName().toString();
            Files.deleteIfExists(f.resolveSibling(n.substring(0, n.length() - 4) + ".txt"));
         }
      }
   }

   private static void delete(Path dir) {
      try (Stream<Path> walk = Files.walk(dir)) {
         walk.sorted(Comparator.reverseOrder()).forEach(p -> {
            try {
               Files.deleteIfExists(p);
            } catch (IOException var2) {
            }
         });
      } catch (IOException var6) {
      }
   }

   static YoutubeFetch.Run run(List<String> command, int timeoutSeconds) throws IOException, InterruptedException {
      Process process = new ProcessBuilder(command).redirectErrorStream(true).redirectInput(Redirect.from(nullFile())).start();
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      Thread reader = new Thread(() -> {
         byte[] b = new byte[4096];

         int n;
         try (InputStream in = process.getInputStream()) {
            while ((n = in.read(b)) > 0) {
               synchronized (out) {
                  out.write(b, 0, n);
                  if (out.size() > 65536) {
                     byte[] keep = Arrays.copyOfRange(out.toByteArray(), out.size() - 8192, out.size());
                     out.reset();
                     out.write(keep, 0, keep.length);
                  }
               }
            }
         } catch (IOException var11) {
         }
      }, "IVF radio process");
      reader.setDaemon(true);
      reader.start();

      try {
         if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
            process.descendants().forEach(ProcessHandle::destroyForcibly);
            process.destroyForcibly();
            return new YoutubeFetch.Run(-1, "timeout");
         }
      } catch (InterruptedException var8) {
         process.descendants().forEach(ProcessHandle::destroyForcibly);
         process.destroyForcibly();
         throw var8;
      }

      reader.join(2000L);
      synchronized (out) {
         return new YoutubeFetch.Run(process.exitValue(), out.toString(StandardCharsets.UTF_8));
      }
   }

   private static File nullFile() {
      return new File(System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows") ? "NUL" : "/dev/null");
   }

   public static final class Failure extends Exception {
      private static final long serialVersionUID = 1L;

      public Failure(String key) {
         super(key);
      }
   }

   public record Result(Path file, String title, long durationMs, String error) {
   }

   record Run(int code, String output) {
   }

   public record Settings(String ytDlp, String ffmpeg, Path cache, int maxSeconds, int kbps, long cacheBytes, int timeoutSeconds) {
   }
}
