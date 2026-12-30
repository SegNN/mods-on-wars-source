package ivf.render.particle;

import java.util.Arrays;

public final class VehicleEmission {
   private final double[] fractions = new double[5];
   private boolean running;
   private int warmup;

   public boolean engine(boolean next) {
      boolean started = next && !this.running;
      this.running = next;
      if (started) {
         this.warmup = 24;
      } else if (this.warmup > 0) {
         this.warmup--;
      }

      if (!next) {
         this.warmup = 0;
         this.fractions[0] = 0.0;
      }

      return started;
   }

   public boolean warming() {
      return this.warmup > 0;
   }

   public int emit(int channel, double rate, double seconds) {
      if (channel < 0
         || channel >= this.fractions.length
         || !Double.isFinite(rate)
         || rate < 0.0
         || rate > 400.0
         || !Double.isFinite(seconds)
         || seconds < 0.0
         || seconds > 0.25) {
         throw new IllegalArgumentException("Particle emission");
      } else if (rate == 0.0) {
         this.fractions[channel] = 0.0;
         return 0;
      } else {
         double accumulated = this.fractions[channel] + rate * seconds;
         int count = (int)Math.floor(accumulated + 1.0E-9);
         this.fractions[channel] = Math.max(0.0, accumulated - count);
         return Math.min(32, count);
      }
   }

   public void idle() {
      Arrays.fill(this.fractions, 0.0);
   }
}
