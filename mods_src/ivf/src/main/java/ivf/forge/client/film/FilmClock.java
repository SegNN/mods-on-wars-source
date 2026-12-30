package ivf.forge.client.film;

import net.minecraft.client.Timer;

final class FilmClock extends Timer {
   private volatile int fps;
   private long frame;
   private long base = System.nanoTime();

   FilmClock() {
      super(20.0F, 0L);
   }

   void lock(int framesPerSecond) {
      this.base = System.nanoTime();
      this.frame = 0L;
      this.partialTick = 0.0F;
      this.fps = framesPerSecond;
   }

   void unlock() {
      this.fps = 0;
   }

   boolean locked() {
      return this.fps > 0;
   }

   long nanos() {
      int f = this.fps;
      return f > 0 ? this.base + this.frame * 1000000000L / f : System.nanoTime();
   }

   public int advanceTime(long millis) {
      int f = this.fps;
      if (f <= 0) {
         return super.advanceTime(millis);
      } else {
         long before = this.frame * 20L / f;
         this.frame++;
         long after = this.frame * 20L / f;
         this.tickDelta = 20.0F / f;
         this.partialTick = (float)(this.frame * 20L % f) / f;
         return (int)(after - before);
      }
   }
}
