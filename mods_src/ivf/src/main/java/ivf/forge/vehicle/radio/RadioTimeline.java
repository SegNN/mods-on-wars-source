package ivf.forge.vehicle.radio;

import java.nio.file.Path;
import java.util.List;

public interface RadioTimeline {
   RadioTimeline.Cue at(long var1);

   static RadioTimeline playlist(List<RadioTimeline.Entry> entries, long epochMs) {
      long total = 0L;

      for (RadioTimeline.Entry e : entries) {
         total += Math.max(1L, e.durationMs());
      }

      long cycle = Math.max(1L, total);
      return now -> {
         long t = Math.max(0L, now - epochMs);
         long round = t / cycle;
         long in = t % cycle;

         for (int i = 0; i < entries.size(); i++) {
            long d = Math.max(1L, entries.get(i).durationMs());
            if (in < d) {
               return new RadioTimeline.Cue(round * entries.size() + i, entries.get(i).file(), in);
            }

            in -= d;
         }

         RadioTimeline.Entry last = entries.get(entries.size() - 1);
         return new RadioTimeline.Cue(round * entries.size() + entries.size() - 1L, last.file(), last.durationMs());
      };
   }

   public record Cue(long serial, Path file, long offsetMs) {
   }

   public record Entry(Path file, long durationMs, String name) {
   }
}
