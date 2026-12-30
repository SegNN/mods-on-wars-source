package ivf.forge.vehicle.radio;

import java.nio.file.Path;
import java.util.function.Function;

public final class RadioPacer {
   public static final long LEAD_MS = 2000L;
   public static final int CHUNK = 8192;
   private RadioTimeline timeline;
   private long serial = -1L;
   private OggTrack track;
   private int sent;
   private boolean header;

   public int step(long nowMs, RadioTimeline tl, Function<Path, OggTrack> tracks, int budget, RadioPacer.Sink sink) {
      if (tl != this.timeline) {
         this.timeline = tl;
         this.serial = -1L;
         this.track = null;
      }

      if (tl == null) {
         return 0;
      } else {
         RadioTimeline.Cue now = tl.at(nowMs);
         RadioTimeline.Cue ahead = tl.at(nowMs + 2000L);
         int used = 0;

         for (int guard = 0; guard < 64 && used < budget; guard++) {
            if (this.track == null) {
               OggTrack t = tracks.apply(now.file());
               if (t == null) {
                  return used;
               }

               this.begin(now.serial(), t, t.offsetAt(now.offsetMs()));
            }

            if (this.header) {
               sink.chunk(true, this.track.data, 0, this.track.headerEnd);
               used += this.track.headerEnd;
               this.header = false;
               if (this.sent > this.track.headerEnd) {
                  continue;
               }
            }

            int target = this.serial == ahead.serial()
               ? this.track.offsetAfter(ahead.offsetMs())
               : (this.serial < ahead.serial() ? this.track.data.length : this.sent);
            if (this.sent < target) {
               int n = Math.min(Math.min(target - this.sent, 8192), Math.max(1, budget - used));
               sink.chunk(false, this.track.data, this.sent, n);
               this.sent += n;
               used += n;
            } else {
               if (this.sent < this.track.data.length || this.serial >= ahead.serial()) {
                  break;
               }

               RadioTimeline.Cue next = now.serial() > this.serial ? now : ahead;
               OggTrack t = tracks.apply(next.file());
               if (t == null) {
                  return used;
               }

               this.begin(next.serial(), t, next == now ? t.offsetAt(now.offsetMs()) : t.offsetAt(0L));
            }
         }

         return used;
      }
   }

   private void begin(long serial, OggTrack t, int from) {
      this.serial = serial;
      this.track = t;
      this.sent = Math.max(from, t.headerEnd);
      this.header = true;
   }

   public interface Sink {
      void chunk(boolean var1, byte[] var2, int var3, int var4);
   }
}
