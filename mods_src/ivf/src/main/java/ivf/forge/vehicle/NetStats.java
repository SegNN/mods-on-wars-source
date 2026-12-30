package ivf.forge.vehicle;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.network.FriendlyByteBuf;

public final class NetStats {
   private static final int WINDOW = 10;
   private static final Map<String, NetStats.Channel> CHANNELS = new LinkedHashMap<>();

   private NetStats() {
   }

   private static long now() {
      return System.nanoTime() / 1000000000L;
   }

   public static synchronized void add(String channel, int bytes) {
      CHANNELS.computeIfAbsent(channel, k -> new NetStats.Channel()).add(now(), bytes);
   }

   public static void counted(String channel, FriendlyByteBuf buffer, Runnable encoder) {
      int start = buffer.writerIndex();
      encoder.run();
      add(channel, buffer.writerIndex() - start);
   }

   public static synchronized List<NetStats.Line> report() {
      ArrayList<NetStats.Line> lines = new ArrayList<>();
      long now = now();

      for (Entry<String, NetStats.Channel> item : CHANNELS.entrySet()) {
         NetStats.Channel c = item.getValue();
         c.roll(now);
         long b = 0L;
         long p = 0L;

         for (int i = 0; i < 10; i++) {
            b += c.bytes[i];
            p += c.packets[i];
         }

         lines.add(new NetStats.Line(item.getKey(), b / 10.0, p / 10.0, p == 0L ? 0.0 : (double)b / p, c.largest, c.totalBytes, c.totalPackets));
      }

      return lines;
   }

   public static synchronized void reset() {
      CHANNELS.clear();
   }

   private static final class Channel {
      final long[] bytes = new long[10];
      final long[] packets = new long[10];
      long second = Long.MIN_VALUE;
      long totalBytes;
      long totalPackets;
      long largest;

      void roll(long now) {
         if (this.second == Long.MIN_VALUE) {
            this.second = now;
         }

         if (now - this.second >= 10L) {
            Arrays.fill(this.bytes, 0L);
            Arrays.fill(this.packets, 0L);
            this.second = now;
         } else {
            while (this.second < now) {
               this.second++;
               int i = (int)(this.second % 10L);
               this.bytes[i] = 0L;
               this.packets[i] = 0L;
            }
         }
      }

      void add(long now, int size) {
         this.roll(now);
         int i = (int)(now % 10L);
         this.bytes[i] = this.bytes[i] + size;
         this.packets[i]++;
         this.totalBytes += size;
         this.totalPackets++;
         if (size > this.largest) {
            this.largest = size;
         }
      }
   }

   public record Line(
      String channel, double bytesPerSecond, double packetsPerSecond, double averagePacket, long largestPacket, long totalBytes, long totalPackets
   ) {
   }
}
