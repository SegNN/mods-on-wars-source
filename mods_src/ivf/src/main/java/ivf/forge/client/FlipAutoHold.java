package ivf.forge.client;

public final class FlipAutoHold {
   public static final double MAX_MOVE = 2.5;
   public static final int BEAT_TICKS = 4;
   public static final int SILENCE_TICKS = 60;
   public static final int SCREEN_GRACE_TICKS = 40;
   private final int entity;
   private final double x;
   private final double y;
   private final double z;
   private FlipAutoHold.Key key;
   private int ticks;
   private int beat;
   private int quiet;
   private boolean watchingScreen;

   public FlipAutoHold(int entity, double x, double y, double z, boolean useKeyDown, boolean screenOpen) {
      this.entity = entity;
      this.x = x;
      this.y = y;
      this.z = z;
      this.watchingScreen = !screenOpen;
      this.key = useKeyDown ? FlipAutoHold.Key.WAIT_FOR_RELEASE : FlipAutoHold.Key.ARMED;
   }

   public int entity() {
      return this.entity;
   }

   public int ticks() {
      return this.ticks;
   }

   public void serverSpoke() {
      this.quiet = 0;
   }

   public FlipAutoHold.Verdict step(double px, double py, double pz, boolean screenOpen, boolean riding, boolean useKeyDown) {
      this.ticks++;
      this.quiet++;
      double dx = px - this.x;
      double dy = py - this.y;
      double dz = pz - this.z;
      if (dx * dx + dy * dy + dz * dz > 6.25) {
         return FlipAutoHold.Verdict.MOVED;
      } else {
         if (screenOpen) {
            if (this.watchingScreen || this.ticks > 40) {
               return FlipAutoHold.Verdict.SCREEN;
            }
         } else {
            this.watchingScreen = true;
         }

         if (riding) {
            return FlipAutoHold.Verdict.RIDING;
         } else {
            switch (this.key) {
               case WAIT_FOR_RELEASE:
                  if (!useKeyDown) {
                     this.key = FlipAutoHold.Key.ARMED;
                  }
                  break;
               case ARMED:
                  if (useKeyDown) {
                     this.key = FlipAutoHold.Key.PRESSED;
                  }
                  break;
               case PRESSED:
                  if (!useKeyDown) {
                     return FlipAutoHold.Verdict.CLICK;
                  }
            }

            return this.quiet > 60 ? FlipAutoHold.Verdict.SILENT : FlipAutoHold.Verdict.CONTINUE;
         }
      }
   }

   public boolean beatDue() {
      if (this.beat-- <= 0) {
         this.beat = 3;
         return true;
      } else {
         return false;
      }
   }

   private static enum Key {
      WAIT_FOR_RELEASE,
      ARMED,
      PRESSED;
   }

   public static enum Verdict {
      CONTINUE,
      MOVED,
      SCREEN,
      RIDING,
      CLICK,
      SILENT;
   }
}
