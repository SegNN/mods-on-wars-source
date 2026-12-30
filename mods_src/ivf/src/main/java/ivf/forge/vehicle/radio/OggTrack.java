package ivf.forge.vehicle.radio;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;

public final class OggTrack {
   public final byte[] data;
   public final int rate;
   public final int headerEnd;
   public final long durationMs;
   private final int[] pageStart;
   private final long[] pageEndMs;

   private OggTrack(byte[] data, int rate, int headerEnd, int[] pageStart, long[] pageEndMs) {
      this.data = data;
      this.rate = rate;
      this.headerEnd = headerEnd;
      this.pageStart = pageStart;
      this.pageEndMs = pageEndMs;
      this.durationMs = pageEndMs.length == 0 ? 0L : pageEndMs[pageEndMs.length - 1];
   }

   public static OggTrack read(Path file, long maxBytes) throws IOException {
      long size = Files.size(file);
      if (size > maxBytes) {
         throw new IOException("too big: " + size);
      } else {
         return parse(Files.readAllBytes(file));
      }
   }

   public static OggTrack parse(byte[] d) throws IOException {
      int at = 0;
      int packets = 0;
      int rate = 0;
      int headerEnd = -1;
      long serial = 0L;
      ArrayList<Integer> starts = new ArrayList<>();
      ArrayList<Long> ends = new ArrayList<>();

      while (at + 27 <= d.length) {
         if (d[at] != 79 || d[at + 1] != 103 || d[at + 2] != 103 || d[at + 3] != 83) {
            throw new IOException("no OggS at " + at);
         }

         long granule = 0L;

         for (int i = 7; i >= 0; i--) {
            granule = granule << 8 | d[at + 6 + i] & 255;
         }

         long pageSerial = 0L;

         for (int i = 3; i >= 0; i--) {
            pageSerial = pageSerial << 8 | d[at + 14 + i] & 255;
         }

         int segments = d[at + 26] & 255;
         int body = 0;
         if (at + 27 + segments <= d.length) {
            int bodyAt = at + 27 + segments;
            if (at == 0) {
               serial = pageSerial;
            } else if (pageSerial != serial) {
               throw new IOException("chained stream");
            }

            int packetStart = bodyAt;

            for (int s = 0; s < segments; s++) {
               int lace = d[at + 27 + s] & 255;
               body += lace;
               if (lace < 255) {
                  if (packets == 0) {
                     if (bodyAt + body > d.length || d[packetStart] != 1 || d[packetStart + 1] != 118) {
                        throw new IOException("not vorbis");
                     }

                     rate = d[packetStart + 12] & 255
                        | (d[packetStart + 13] & 255) << 8
                        | (d[packetStart + 14] & 255) << 16
                        | (d[packetStart + 15] & 255) << 24;
                  }

                  packets++;
                  packetStart = bodyAt + body;
               }
            }

            int next = bodyAt + body;
            if (next <= d.length) {
               if (headerEnd < 0) {
                  if (packets >= 3) {
                     headerEnd = next;
                  }
               } else if (granule >= 0L && rate > 0) {
                  starts.add(at);
                  ends.add(granule * 1000L / rate);
               }

               at = next;
               continue;
            }
         }
         break;
      }

      if (rate > 0 && headerEnd >= 0 && !starts.isEmpty()) {
         int[] sx = new int[starts.size()];
         long[] e = new long[sx.length];

         for (int i = 0; i < sx.length; i++) {
            sx[i] = starts.get(i);
            e[i] = ends.get(i);
         }

         return new OggTrack(at < d.length ? Arrays.copyOf(d, at) : d, rate, headerEnd, sx, e);
      } else {
         throw new IOException("no audio");
      }
   }

   private int page(long ms) {
      int lo = 0;
      int hi = this.pageEndMs.length - 1;

      while (lo < hi) {
         int mid = lo + hi >>> 1;
         if (this.pageEndMs[mid] < ms) {
            lo = mid + 1;
         } else {
            hi = mid;
         }
      }

      return lo;
   }

   public int offsetAt(long ms) {
      return ms <= 0L ? this.pageStart[0] : this.pageStart[this.page(ms)];
   }

   public int offsetAfter(long ms) {
      int p = this.page(ms);
      return p + 1 < this.pageStart.length ? this.pageStart[p + 1] : this.data.length;
   }
}
